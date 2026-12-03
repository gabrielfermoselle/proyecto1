# Fletes Tucumán — app web

Next.js 15 (App Router) + TypeScript estricto + Prisma + PostgreSQL/PostGIS + NextAuth.

## Puesta en marcha

```bash
cp .env.example .env        # completar DATABASE_URL, DIRECT_URL y NEXTAUTH_SECRET
npm install                 # también genera el cliente de Prisma
npm run db:deploy           # aplica las migraciones (incluye PostGIS, CHECKs e índices GIST)
npm run db:seed             # BORRA todo y carga los datos de demo de Tucumán
npm run dev
```

Para producción, ver [DEPLOY.md](DEPLOY.md).

Usuarios de demo (contraseña `Demo1234`): `ana@demo.test` (cliente), `carlos@demo.test` (fletero),
`admin@demo.test` (admin), `diego@demo.test` (fletero con onboarding pendiente). La lista completa
se imprime al final del seed.

## Scripts

| Script                          | Qué hace                                                          |
| ------------------------------- | ----------------------------------------------------------------- |
| `npm run typecheck`             | `tsc` con `strict`, `noUncheckedIndexedAccess` y `exactOptional…` |
| `npm run lint`                  | ESLint (el dominio no puede importar Prisma, Next ni `lib/`)      |
| `npm test`                      | Todos los tests de Vitest: unitarios y de integración             |
| `npm run test:unit`             | Solo los unitarios (dominio, SQL con PGlite), sin base            |
| `npm run test:ui`               | Los unitarios en el navegador, con la interfaz de Vitest          |
| `npx vitest run --project db`   | Server Actions contra Postgres + PostgREST (ver más abajo)        |
| `npm run e2e:servidor`          | App con el seed de demo en :3000 para los e2e de Katalon          |
| `npm run db:migrate`            | Crea una migración nueva en desarrollo                            |
| `npm run db:studio`             | Prisma Studio                                                     |

## Arquitectura

```
prisma/            schema, migraciones (SQL con PostGIS/CHECKs) y seed
src/domain/        lógica pura y testeada: geo, carga, precio, roles, catálogos
src/lib/           infraestructura de servidor: env, prisma, auth, sesión, createAction
src/features/<x>/  cada feature con sus schemas Zod, actions y componentes
src/components/    ui/ (shadcn) y shared/ (componentes reutilizables)
src/app/           rutas: (auth), cliente/, fletero/, admin/, panel/
```

- **Autorización en dos capas**: el middleware redirige por rol; cada layout, página y Server
  Action vuelve a verificar contra la base (`requireRol`, `createAction`).
- **Geo**: `baseGeo` y `origenGeo` son columnas `GENERATED` a partir de lat/lng, con índice GIST.
  En el schema llevan `@default(dbgenerated())` para que Prisma no intente modificarlas.
- **Ciclo del flete**: `domain/ciclo-flete.ts` define las etapas (SOLICITADO → PRESUPUESTADO →
  CONFIRMADO → EN_CAMINO_A_ORIGEN → CARGANDO → EN_TRASLADO → DESCARGANDO → ENTREGADO → CERRADO, más
  CANCELADO), quién mueve cada una y sus condiciones. Las dos primeras se derivan de la solicitud;
  desde CONFIRMADO la etapa se guarda en el flete. Todo cambio pasa por `features/fletes/servicio.ts`:
  una transacción que bloquea el flete, revalida con el dominio, guarda el historial (con la
  ubicación opcional del fletero), deja el mensaje en el chat y avisa en vivo después del commit.
- **Inventario digital**: un control por ítem y fase (check-in al cargar, check-out al descargar,
  recepción del cliente), con observación y foto opcionales, reclamos y firmas de conformidad. El
  comprobante PDF sale de `/api/fletes/[id]/comprobante` (`@react-pdf/renderer`).
- **Supabase (opcional)**: Realtime para el chat y el seguimiento en vivo, y Storage para las fotos.
  Sin las variables `SUPABASE_*`, todo funciona con consultas periódicas y sin carga de fotos.
- **Áreas**: el cliente publica solicitudes, compara presupuestos y sigue sus fletes; el fletero
  presupuesta y opera el flete desde el celular; el admin gestiona cuentas, verifica fleteros y
  resuelve reclamos.
- **Mantenimiento diario** (`features/mantenimiento`, cron en el `vercel.json` de la raíz): vence solicitudes,
  avisa por fletes demorados, borra fotos abandonadas (cada subida firmada queda registrada como
  pendiente hasta que se adjunta) y limpia el limitador.
- **Tests de integración** (`*.db.test.ts`): corren contra el Postgres + PostgREST de
  `test/e2e/docker-compose.yml` (los mismos servicios que el CI), con `TEST_DATABASE_URL`,
  `POSTGREST_URL` y `PGRST_JWT_SECRET` como en `.github/workflows/web.yml`. La sesión de NextAuth se
  simula en `test/db/sesion.ts`.
  `src/lib/autorizacion.db.test.ts` prueba cada Server Action sin sesión, con cada rol prohibido y
  sobre recursos ajenos; una acción nueva que no se sume ahí hace fallar la suite.
- **e2e y unitarios cortos con Katalon** (`../katalon`): 10 chequeos cortos de API e interfaz y 10
  recorridos completos (registro, acceso por rol, buscador y el ciclo del flete) contra la app
  levantada con `npm run e2e:servidor`. Cómo abrirlos, correrlos y ver los reportes:
  [`katalon/README.md`](../katalon/README.md).
- **Windows**: si Vitest falla en todos los archivos con `Cannot read properties of undefined
  (reading 'config')`, la terminal abrió la carpeta como `c:\` (en minúscula, pasa en VS Code).
  Hacer `cd C:\Work\Final\web` (con mayúscula) y volver a correrlo.
- **CI** (`.github/workflows/web.yml`): lint, tipos y unitarios; integración contra PostGIS. Los e2e
  de Katalon se corren desde Katalon Studio.
