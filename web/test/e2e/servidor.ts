// Servidor de los e2e de Katalon (../katalon): Postgres de prueba + PostgREST, el seed de demo y Next.
// Se arranca con `npm run e2e:servidor` después de `docker compose -f test/e2e/docker-compose.yml up -d`.
// Cada arranque BORRA la base de prueba y vuelve a cargar el seed. Con E2E_PROD=1 usa `next start`
// sobre un build previo.
import { spawn, type SpawnOptions } from "node:child_process";
import { rmSync } from "node:fs";
import { publicarSupabaseDePrueba } from "../db/puente-supabase";
import { aplicarSql, vaciarBase } from "../db/sql";
import { ARCHIVO_CORREOS } from "./correos";

const argPuerto = process.argv.indexOf("--puerto");
const PUERTO = (argPuerto >= 0 ? process.argv[argPuerto + 1] : undefined) ?? process.env.E2E_PUERTO ?? "3100";

/** `npx …` como proceso hijo. Nunca sincrónico: PGlite atiende las consultas en este mismo proceso. */
function npx(args: string[], opciones: SpawnOptions) {
  return spawn("npx", args, { stdio: "inherit", shell: process.platform === "win32", ...opciones });
}

function esperar(hijo: ReturnType<typeof npx>): Promise<void> {
  return new Promise((resolve, reject) =>
    hijo.on("exit", (codigo) =>
      codigo === 0 ? resolve() : reject(new Error(`El seed salió con código ${codigo}`)),
    ),
  );
}

async function main() {
  // Por defecto, los servicios de test/e2e/docker-compose.yml (los mismos que usa el CI).
  const url = process.env.TEST_DATABASE_URL || "postgresql://postgres:postgres@localhost:5432/fletes_test";
  process.env.POSTGREST_URL ||= "http://127.0.0.1:3001";
  const { hostname, pathname } = new URL(url);
  if (!["localhost", "127.0.0.1"].includes(hostname) || !/test/i.test(pathname)) {
    throw new Error(`TEST_DATABASE_URL tiene que ser una base local cuyo nombre incluya "test": se borra entera.`);
  }
  try {
    await vaciarBase(url);
  } catch (e) {
    if ((e as { code?: string }).code === "ECONNREFUSED") {
      console.error(
        `\nNo hay un Postgres escuchando en ${hostname}:${new URL(url).port || 5432}.\n` +
          "Levantá primero la base de prueba (necesita Docker Desktop abierto):\n" +
          "  docker compose -f test/e2e/docker-compose.yml up -d\n" +
          "y después volvé a correr npm run e2e:servidor.\n",
      );
      process.exit(1);
    }
    throw e;
  }
  await aplicarSql(url);
  await publicarSupabaseDePrueba(url);
  const env = {
    ...process.env,
    DATABASE_URL: url,
    NEXTAUTH_URL: `http://localhost:${PUERTO}`,
    NEXTAUTH_SECRET: "secreto-de-e2e-con-mas-de-32-caracteres",
    SUPABASE_URL: process.env.SUPABASE_URL || "",
    SUPABASE_ANON_KEY: process.env.SUPABASE_ANON_KEY || "",
    SUPABASE_SERVICE_ROLE_KEY: process.env.SUPABASE_SERVICE_ROLE_KEY || "",
    SUPABASE_JWT_SECRET: process.env.SUPABASE_JWT_SECRET || "",
    // Sin Resend: los emails van a un archivo que leen los tests.
    RESEND_API_KEY: "",
    CORREO_ARCHIVO: ARCHIVO_CORREOS,
  };
  rmSync(ARCHIVO_CORREOS, { force: true });

  await esperar(npx(["tsx", "prisma/seed.ts"], { env: { ...env, NODE_ENV: "test" } }));

  const prod = process.env.E2E_PROD === "1";
  // En desarrollo, Turbopack: compila cada página mucho más rápido que webpack.
  const next = npx(prod ? ["next", "start", "-p", PUERTO] : ["next", "dev", "--turbopack", "-p", PUERTO], {
    env,
  });

  const terminar = () => {
    next.kill();
    process.exit(0);
  };
  process.on("SIGINT", terminar);
  process.on("SIGTERM", terminar);
  next.on("exit", (codigo) => {
    process.exit(codigo ?? 1);
  });
}

main().catch((e: unknown) => {
  console.error(e);
  process.exit(1);
});
