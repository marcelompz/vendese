-- Script de inicialización de PostgreSQL para @vendese (modo servidor)
-- Se ejecuta automáticamente al primer arranque del contenedor postgres
-- (cuando el volumen PGDATA está vacío).
--
-- Crea la base de datos y el usuario si no existen (POSTGRES_DB/POSTGRES_USER
-- ya los crea docker-entrypoint.sh; este script es para objetos adicionales
-- o para reejecutarse de forma idempotente).

\set ON_ERROR_STOP off

-- Base de datos (ya creada por POSTGRES_DB, pero asegura existencia)
SELECT 'CREATE DATABASE vendese_test' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'vendese_test')\gexec

-- Usuario (ya creado por POSTGRES_USER/POSTGRES_PASSWORD)
DO $$
BEGIN
   IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'vendese') THEN
      CREATE ROLE vendese LOGIN PASSWORD '41c51e0a1fdaa234815dafd3cfa28659';
   END IF;
END
$$;

-- Concesión de privilegios sobre la base de datos
GRANT ALL PRIVILEGES ON DATABASE vendese_test TO vendese;

-- Extensiones útiles (opcional)
CREATE EXTENSION IF NOT EXISTS pg_stat_statements;
