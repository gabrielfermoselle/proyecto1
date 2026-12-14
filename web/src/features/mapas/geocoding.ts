// Geocodificación con Photon (komoot), sobre datos de OpenStreetMap. A diferencia de
// Nominatim, Photon admite autocompletar mientras se escribe. Se limita a la provincia de Tucumán.
//
// A OpenStreetMap le faltan muchas alturas en Tucumán. Si la calle existe pero la altura no,
// se ofrece la calle con la altura escrita, marcada como aproximada, para que el usuario
// ajuste el pin. Nunca se sugiere otra calle que casualmente tenga ese número.
//
// El servidor público de Photon se cae seguido. Si no responde, se usa Nominatim (mismos datos
// de OpenStreetMap) durante unos minutos, adaptando sus resultados a la forma de Photon.

import { CENTRO_TUCUMAN, haversineKm, REGION_SERVICIO, type Coordenadas } from "@/domain/geo";

const PHOTON = "https://photon.komoot.io";
const NOMINATIM = "https://nominatim.openstreetmap.org";
const ESPERA_PHOTON_MS = 4000;
const ESPERA_NOMINATIM_MS = 8000;
const PAUSA_PHOTON_MS = 5 * 60_000;
let photonCaidoHasta = 0;
const BBOX = `${REGION_SERVICIO.lngMin},${REGION_SERVICIO.latMin},${REGION_SERVICIO.lngMax},${REGION_SERVICIO.latMax}`;
const MAX_RESULTADOS = 6;

export interface ResultadoDireccion extends Coordenadas {
  /** Texto para mostrar y guardar, p. ej. "Av. Roca 420, Barrio Sur, San Miguel de Tucumán". */
  direccion: string;
  id: string;
  /** La calle existe pero no esa altura: el punto es de la calle y hay que ajustar el pin. */
  aproximada: boolean;
}

export interface FeaturePhoton {
  geometry: { coordinates: [number, number] };
  properties: {
    osm_id?: number;
    type?: string;
    name?: string;
    street?: string;
    housenumber?: string;
    district?: string;
    locality?: string;
    city?: string;
    county?: string;
    state?: string;
  };
}

type Propiedades = FeaturePhoton["properties"];

const normalizar = (texto: string) =>
  texto
    .normalize("NFD")
    .replace(/\p{Diacritic}/gu, "")
    .toLowerCase();

const palabrasDe = (texto: string) =>
  normalizar(texto)
    .split(/[^a-z0-9]+/)
    .filter(Boolean);

const IGNORADAS = new Set([
  "av",
  "avda",
  "avenida",
  "calle",
  "pje",
  "pasaje",
  "bv",
  "bulevar",
  "boulevard",
  "gral",
  "general",
  "dr",
  "doctor",
  "de",
  "del",
  "la",
  "las",
  "los",
  "el",
  "y",
]);

/** Separa lo escrito en palabras de la calle (y la ciudad, si la puso) y la altura. */
export function partesConsulta(texto: string): { palabras: string[]; altura: string | null } {
  const tokens = palabrasDe(texto);
  const iAltura = tokens.findLastIndex((t) => /^\d{1,5}$/.test(t));
  // "24 de Septiembre": un número solo, al principio, es parte del nombre de la calle.
  const altura = iAltura > 0 ? tokens[iAltura]! : null;
  const palabras = tokens.filter(
    (t, i) => (altura === null || i !== iAltura) && t.length > 1 && !IGNORADAS.has(t),
  );
  return { palabras, altura };
}

/** Iguales, o a una letra de distancia en palabras largas ("septiembre" / "setiembre"). */
function parecidas(a: string, b: string): boolean {
  if (a === b || (a.length >= 3 && b.startsWith(a))) return true;
  if (Math.min(a.length, b.length) < 6 || Math.abs(a.length - b.length) > 1) return false;
  let i = 0;
  let j = 0;
  let diferencias = 0;
  while (i < a.length && j < b.length) {
    if (a[i] === b[j]) {
      i++;
      j++;
      continue;
    }
    if (++diferencias > 1) return false;
    if (a.length > b.length) i++;
    else if (b.length > a.length) j++;
    else {
      i++;
      j++;
    }
  }
  return diferencias + (a.length - i) + (b.length - j) <= 1;
}

/** Cada palabra escrita aparece en la calle o en la zona del resultado (no en el nombre de un local). */
function coincide(calle: string | undefined, p: Propiedades, palabras: string[]): boolean {
  if (!calle) return false;
  const delResultado = palabrasDe(
    [calle, p.district, p.locality, p.city, p.county].filter(Boolean).join(" "),
  );
  return palabras.every((palabra) => delResultado.some((w) => parecidas(palabra, w)));
}

function etiqueta({ name, street, housenumber, district, locality, city, county }: Propiedades): string {
  const calle = street ? [street, housenumber].filter(Boolean).join(" ") : undefined;
  const principal = calle && name && name !== street ? `${name}, ${calle}` : (calle ?? name);
  const partes = [principal, district ?? locality, city ?? county].filter((p): p is string => Boolean(p));
  return [...new Set(partes)].join(", ");
}

function resultado(
  feature: FeaturePhoton,
  i: number,
  props: Propiedades,
  aproximada: boolean,
): ResultadoDireccion {
  const [lng, lat] = feature.geometry.coordinates;
  return { id: `${feature.properties.osm_id ?? i}-${i}`, lat, lng, direccion: etiqueta(props), aproximada };
}

const enTucuman = (f: FeaturePhoton) => normalizar(f.properties.state ?? "") === "tucuman";

/**
 * Se queda con lo que corresponde a lo escrito: con altura, solo esa calle con esa altura
 * (exacta) o esa calle sin la altura (aproximada). Sin altura, todo lo que esté en Tucumán.
 */
export function elegirResultados(features: FeaturePhoton[], texto: string): ResultadoDireccion[] {
  const { palabras, altura } = partesConsulta(texto);
  const resultados = features.filter(enTucuman).flatMap((f, i): ResultadoDireccion[] => {
    const p = f.properties;
    if (!altura) return [resultado(f, i, p, false)];
    if (p.type === "house") {
      return p.housenumber === altura && coincide(p.street, p, palabras) ? [resultado(f, i, p, false)] : [];
    }
    const { name: nombreCalle, ...zona } = p;
    if (p.type === "street" && nombreCalle && coincide(nombreCalle, p, palabras)) {
      return [resultado(f, i, { ...zona, street: nombreCalle, housenumber: altura }, true)];
    }
    return [];
  });
  const vistas = new Set<string>();
  const cercania = (r: ResultadoDireccion) => haversineKm(r, CENTRO_TUCUMAN);
  // Primero las exactas; las aproximadas (misma calle en varias ciudades), de la capital hacia afuera.
  const ordenados = [
    ...resultados.filter((r) => !r.aproximada),
    ...resultados.filter((r) => r.aproximada).sort((a, b) => cercania(a) - cercania(b)),
  ];
  return ordenados
    .filter((r) => r.direccion !== "" && !vistas.has(r.direccion) && vistas.add(r.direccion))
    .slice(0, MAX_RESULTADOS);
}

export interface LugarNominatim {
  osm_id?: number;
  lat: string;
  lon: string;
  category?: string;
  name?: string;
  address?: {
    house_number?: string;
    road?: string;
    pedestrian?: string;
    suburb?: string;
    quarter?: string;
    neighbourhood?: string;
    city?: string;
    town?: string;
    village?: string;
    state_district?: string;
    state?: string;
  };
}

/** Lleva un lugar de Nominatim a la forma de Photon, para filtrarlo y mostrarlo igual. */
export function desdeNominatim(lugar: LugarNominatim): FeaturePhoton {
  const a = lugar.address ?? {};
  const calle = a.road ?? a.pedestrian;
  const tipo = a.house_number ? "house" : lugar.category === "highway" ? "street" : undefined;
  const props = {
    osm_id: lugar.osm_id,
    type: tipo,
    name: tipo === "street" ? lugar.name || calle : lugar.name,
    street: tipo === "street" ? undefined : calle,
    housenumber: a.house_number,
    district: a.suburb ?? a.quarter ?? a.neighbourhood,
    city: a.city ?? a.town ?? a.village,
    county: a.state_district,
    state: a.state,
  };
  return {
    geometry: { coordinates: [Number(lugar.lon), Number(lugar.lat)] },
    properties: Object.fromEntries(
      Object.entries(props).filter(([, v]) => v !== undefined && v !== ""),
    ) as Propiedades,
  };
}

/** `fetch` que se corta a los `ms`, o antes si quien llama cancela. */
async function pedir(url: string, ms: number, signal?: AbortSignal): Promise<Response> {
  const controlador = new AbortController();
  const cortar = () => controlador.abort();
  const reloj = setTimeout(cortar, ms);
  signal?.addEventListener("abort", cortar, { once: true });
  try {
    return await fetch(url, { signal: controlador.signal });
  } finally {
    clearTimeout(reloj);
    signal?.removeEventListener("abort", cortar);
  }
}

async function conRespaldo<T>(
  photon: () => Promise<T>,
  nominatim: () => Promise<T>,
  signal?: AbortSignal,
): Promise<T> {
  if (Date.now() >= photonCaidoHasta) {
    try {
      return await photon();
    } catch (e) {
      if (signal?.aborted) throw e;
      photonCaidoHasta = Date.now() + PAUSA_PHOTON_MS;
    }
  }
  return nominatim();
}

async function consultar(texto: string, signal?: AbortSignal): Promise<FeaturePhoton[]> {
  const error = new Error("No pudimos buscar direcciones en este momento.");
  return conRespaldo(
    async () => {
      const params = new URLSearchParams({
        q: texto,
        limit: "15",
        bbox: BBOX,
        lat: String(CENTRO_TUCUMAN.lat),
        lon: String(CENTRO_TUCUMAN.lng),
      });
      const respuesta = await pedir(`${PHOTON}/api/?${params}`, ESPERA_PHOTON_MS, signal);
      if (!respuesta.ok) throw error;
      const json = (await respuesta.json()) as { features: FeaturePhoton[] };
      return json.features;
    },
    async () => {
      const params = new URLSearchParams({
        q: texto,
        format: "jsonv2",
        addressdetails: "1",
        limit: "15",
        countrycodes: "ar",
        viewbox: BBOX,
        bounded: "1",
        "accept-language": "es",
      });
      const respuesta = await pedir(`${NOMINATIM}/search?${params}`, ESPERA_NOMINATIM_MS, signal);
      if (!respuesta.ok) throw error;
      return ((await respuesta.json()) as LugarNominatim[]).map(desdeNominatim);
    },
    signal,
  );
}

export async function buscarDirecciones(texto: string, signal?: AbortSignal): Promise<ResultadoDireccion[]> {
  const encontrados = elegirResultados(await consultar(texto, signal), texto);
  const { altura } = partesConsulta(texto);
  if (encontrados.length > 0 || !altura) return encontrados;
  // Photon a veces no devuelve la calle si la altura no existe: se busca la calle sola.
  const sinAltura = texto.replace(new RegExp(`\\b${altura}\\b`), " ");
  return elegirResultados(await consultar(sinAltura, signal), texto);
}

/** Dirección aproximada de un punto del mapa (cuando el usuario arrastra el pin). */
export async function direccionDePunto(
  { lat, lng }: Coordenadas,
  signal?: AbortSignal,
): Promise<string | null> {
  const primera = await conRespaldo(
    async () => {
      const params = new URLSearchParams({ lat: String(lat), lon: String(lng), limit: "1" });
      const respuesta = await pedir(`${PHOTON}/reverse?${params}`, ESPERA_PHOTON_MS, signal);
      if (!respuesta.ok) throw new Error("Photon no respondió");
      const json = (await respuesta.json()) as { features: FeaturePhoton[] };
      return json.features[0];
    },
    async () => {
      const params = new URLSearchParams({
        lat: String(lat),
        lon: String(lng),
        format: "jsonv2",
        addressdetails: "1",
        "accept-language": "es",
      });
      const respuesta = await pedir(`${NOMINATIM}/reverse?${params}`, ESPERA_NOMINATIM_MS, signal);
      if (!respuesta.ok) return undefined;
      const lugar = (await respuesta.json()) as LugarNominatim | { error: string };
      return "lat" in lugar ? desdeNominatim(lugar) : undefined;
    },
    signal,
  );
  return primera ? etiqueta(primera.properties) || null : null;
}
