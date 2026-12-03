// Aplica el SQL de las migraciones y las funciones de la app. No usa Prisma.
import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import pg from "pg";

const ROLES = `
DO $$ BEGIN CREATE ROLE anon NOLOGIN; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE ROLE authenticated NOLOGIN; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE ROLE service_role NOLOGIN BYPASSRLS; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
`;

/**
 * Deja la base de prueba vacía (borra el esquema public con todo lo que tiene, PostGIS incluido)
 * para que las migraciones se puedan volver a aplicar sobre la misma base. Solo la llaman
 * global-setup y el servidor de e2e, que antes comprueban que la base sea local y de "test".
 */
export async function vaciarBase(databaseUrl: string) {
  const cliente = new pg.Client({ connectionString: databaseUrl });
  await cliente.connect();
  try {
    await cliente.query(`
      DROP SCHEMA IF EXISTS public CASCADE;
      CREATE SCHEMA public AUTHORIZATION pg_database_owner;
      GRANT USAGE ON SCHEMA public TO PUBLIC;
    `);
  } finally {
    await cliente.end();
  }
}

export async function aplicarSql(databaseUrl: string) {
  const cliente = new pg.Client({ connectionString: databaseUrl });
  await cliente.connect();
  try {
    const carpeta = join(process.cwd(), "prisma/migrations");
    for (const m of readdirSync(carpeta)
      .filter((d) => /^\d+_/.test(d))
      .sort()) {
      await cliente.query(readFileSync(join(carpeta, m, "migration.sql"), "utf8"));
    }
    await cliente.query(ROLES);
    await cliente.query(readFileSync(join(process.cwd(), "supabase/funciones.sql"), "utf8"));
  } finally {
    await cliente.end();
  }
}

export async function notificarPostgrest(databaseUrl: string) {
  const cliente = new pg.Client({ connectionString: databaseUrl });
  await cliente.connect();
  try {
    await cliente.query("NOTIFY pgrst, 'reload schema'");
  } finally {
    await cliente.end();
  }
}
