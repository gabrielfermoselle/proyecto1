import { describe, expect, it } from "vitest";
import { crearCliente, crearSolicitud } from "../../../../test/db/fabrica";
import { leerParametrosBuscador } from "./parametros";
import { resolverReferencia } from "./queries";

// Referencia del buscador: de quién es la solicitud y qué pasa sin dirección. Los filtros, la
// distancia y el orden de las tarjetas los cubre buscador.integration.test.ts.

describe("referencia del buscador", () => {
  it("sin dirección habitual ni otra referencia, busca sin punto", async () => {
    const c = await crearCliente();
    const r = await resolverReferencia(c.clienteProfile!.id, leerParametrosBuscador({}));
    expect(r).toEqual({ tipo: "habitual", punto: null, etiqueta: null, carga: null });
  });

  it("usa el origen y la carga de una solicitud abierta propia", async () => {
    const c = await crearCliente();
    const s = await crearSolicitud(c);
    const r = await resolverReferencia(
      c.clienteProfile!.id,
      leerParametrosBuscador({ ref: "solicitud", solicitud: s.id }),
    );
    expect(r.tipo).toBe("solicitud");
    expect(r.punto).toEqual({ lat: -26.8405, lng: -65.2062 });
    expect(r.carga).toEqual({ distanciaKm: 3.2, pesoTotalKg: 0, volumenTotalM3: 0, ayudantes: 0 });
  });

  it("ignora la solicitud de otro cliente: no revela su origen ni su carga", async () => {
    const duenia = await crearCliente("Duenia");
    const ajena = await crearSolicitud(duenia);
    const intrusa = await crearCliente("Intrusa");

    const r = await resolverReferencia(
      intrusa.clienteProfile!.id,
      leerParametrosBuscador({ ref: "solicitud", solicitud: ajena.id }),
    );
    expect(r).toEqual({ tipo: "habitual", punto: null, etiqueta: null, carga: null });
  });

  it("ignora una solicitud propia que ya no está abierta", async () => {
    const c = await crearCliente();
    const s = await crearSolicitud(c, { estado: "ADJUDICADA" });
    const r = await resolverReferencia(c.clienteProfile!.id, leerParametrosBuscador({ ref: "solicitud", solicitud: s.id }));
    expect(r.carga).toBeNull();
  });
});
