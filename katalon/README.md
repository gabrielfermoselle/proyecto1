# Tests de Katalon: e2e y unitarios cortos

Proyecto de **Katalon Studio** que prueba la app de `web/` desde afuera: por el navegador
(Chrome) y por HTTP. Los tests de reglas internas (dominio, autorización por acción,
concurrencia) siguen en Vitest, en `web/src/**/*.test.ts`.

## Qué hay

| Suite | Casos | Qué prueba | Necesita |
|---|---|---|---|
| `Test Suites/Unitarios` | U01–U10 | Un chequeo cada uno: API privadas sin sesión (401), cron sin secreto, `x-request-id`, redirección al login, 404, login incorrecto, validaciones del registro y del pedido nuevo | App levantada (U07 y U10 usan cuentas del seed) |
| `Test Suites/E2E` | E01–E10 | Registro de cliente y de fletero, volver a la página pedida después del login, acceso por rol, cerrar sesión, buscador con precio estimado y **el ciclo del flete** (E07 a E10: presupuesto → aceptación → chat → primera etapa) | App levantada **con el seed recién cargado** |
| `Test Suites/Todos` | — | Colección: corre Unitarios y después E2E | Lo mismo que E2E |

```
katalon/
├── FletesTucuman.prj          ← el archivo que abre Katalon
├── Profiles/default.glbl      ← baseUrl, claveDemo y solicitudDemo
├── Keywords/fletes/           ← Web (clics, campos por su etiqueta, esperas), Sesion y Http
├── Test Cases/{Unitarios,E2E} ← un caso por archivo, con su descripción
├── Scripts/…                  ← el código Groovy de cada caso
└── Test Suites/               ← Unitarios, E2E y la colección Todos
```

Los casos no usan el Object Repository: ubican los elementos como los ve una persona (la etiqueta
de un campo, el texto de un botón) con `fletes.Web`. Ejemplo:

```groovy
Web.escribir(Web.campo('Email'), 'ana@demo.test')
Web.clic(Web.boton('Ingresar'))
Web.esperarRuta('/cliente')
```

## Cómo correrlos

1. **Instalar Katalon Studio** (gratis, con cuenta de Katalon): https://katalon.com/download.
   Trae su propio Chrome driver.
2. **Levantar la app con el seed de demo**, desde `web/` (necesita Docker Desktop):

   ```powershell
   docker compose -f test/e2e/docker-compose.yml up -d   # Postgres + PostGIS y PostgREST, como en el CI
   npm run e2e:servidor                                  # migraciones + seed + Next en http://localhost:3000
   ```

   `e2e:servidor` **borra la base de prueba y vuelve a cargar el seed** cada vez que arranca, y
   se niega a correr contra una base que no sea local y no tenga "test" en el nombre. No usa la
   base de `web/.env`.
3. En Katalon: **File → Open Project** → elegir la carpeta `katalon/`.
4. En el **Test Explorer** (panel izquierdo), abrir `Test Suites/Todos` (o `Unitarios` / `E2E`) y
   tocar **Run** (▶) con **Chrome**.

Antes de repetir la suite E2E hay que reiniciar `npm run e2e:servidor`: E07 a E10 modifican el
pedido "Bicicleta y caja de herramientas" del seed y solo funcionan una vez por carga. Los
Unitarios se pueden repetir cuando se quiera. Para apuntar a otra dirección, cambiar `baseUrl` en
**Profiles → default**.

## Cómo ver los resultados

- **Mientras corre**: la pestaña **Log Viewer** muestra cada paso en verde o rojo; si un caso
  falla, el mensaje dice qué no se vio y en qué ruta (`No se ve en /cliente: …`).
- **Al terminar**: en el Test Explorer, carpeta **Reports → \<fecha y hora\>**: resumen por suite
  con pasados y fallados, duración y el log de cada caso. Desde ahí, **Export → HTML / PDF / CSV**
  para entregarlo o compartirlo.
- **Con Katalon TestOps** (opcional, con la misma cuenta): en **Project → Settings → Integrations
  → Katalon TestOps** se activa el envío y cada corrida queda en el panel web con su historial.

## Problemas comunes

- **"La app no deja crear más cuentas"** (E01 / E02): la app permite 5 cuentas por hora desde la
  misma conexión y cada corrida de la suite crea 2. Reiniciar `npm run e2e:servidor` vuelve a
  cargar el seed y pone ese contador en cero.
- **"React no la hidrató"**: la página no terminó de cargar en 30 s. Con `npm run e2e:servidor`
  (que usa `next dev`) la primera visita a cada página compila y tarda; volver a correr el caso
  suele alcanzar.
- **No correr las suites contra la base de `web/.env`** (`npm run dev`): E01 y E02 crearían cuentas
  reales y E07 a E10 necesitan las cuentas del seed, que ahí no existen.

## Por qué no corren en el CI

Correr Katalon por línea de comandos (Katalon Runtime Engine) necesita una licencia paga. El CI
(`.github/workflows/web.yml`) corre lint, tipos y los tests de Vitest (unitarios y de
integración); los de Katalon se corren desde Katalon Studio antes de cada entrega.
