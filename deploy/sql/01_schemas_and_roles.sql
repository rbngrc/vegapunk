-- Vegapunk: separacion logica de datos por aplicacion.
--
-- Este script es idempotente y NO mueve ni borra datos.
-- Crea los schemas y los usuarios de base de datos con permisos limitados
-- a su propio schema. Los passwords se asignan fuera del repositorio:
--
--   ALTER ROLE vegapunk_app PASSWORD '<secreto>';
--   ALTER ROLE franky_app   PASSWORD '<secreto>';
--   ALTER ROLE robin_app    PASSWORD '<secreto>';
--
-- Ejecutar como superusuario (necesario para PostGIS y para crear roles).
-- Volver a ejecutarlo despues de mover tablas con 02 para refrescar los GRANT
-- sobre las tablas movidas. Ver tambien la transferencia de propiedad (OWNER)
-- en 02: las futuras migraciones Flyway necesitan ser propietarias de la tabla.

CREATE EXTENSION IF NOT EXISTS postgis;

CREATE SCHEMA IF NOT EXISTS vegapunk;
CREATE SCHEMA IF NOT EXISTS franky;
CREATE SCHEMA IF NOT EXISTS robin;

-- Endurecimiento: los roles de aplicacion no deben poder crear objetos en
-- `public` (solo lo necesitan para PostGIS y el perfil legacy con superusuario).
REVOKE CREATE ON SCHEMA public FROM PUBLIC;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'vegapunk_app') THEN
        CREATE ROLE vegapunk_app LOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'franky_app') THEN
        CREATE ROLE franky_app LOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'robin_app') THEN
        CREATE ROLE robin_app LOGIN;
    END IF;
END
$$;

REVOKE ALL ON SCHEMA vegapunk FROM PUBLIC;
REVOKE ALL ON SCHEMA franky FROM PUBLIC;
REVOKE ALL ON SCHEMA robin FROM PUBLIC;

-- Vegapunk: identidad y autorizacion.
GRANT USAGE, CREATE ON SCHEMA vegapunk TO vegapunk_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA vegapunk TO vegapunk_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA vegapunk TO vegapunk_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA vegapunk
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO vegapunk_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA vegapunk
    GRANT USAGE, SELECT ON SEQUENCES TO vegapunk_app;

-- Franky: trazabilidad de madera.
GRANT USAGE, CREATE ON SCHEMA franky TO franky_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA franky TO franky_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA franky TO franky_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA franky
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO franky_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA franky
    GRANT USAGE, SELECT ON SEQUENCES TO franky_app;

-- Robin: presupuestos y seguimiento de obra.
GRANT USAGE, CREATE ON SCHEMA robin TO robin_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA robin TO robin_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA robin TO robin_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA robin
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO robin_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA robin
    GRANT USAGE, SELECT ON SEQUENCES TO robin_app;

-- Sin grants cruzados: franky_app no puede leer robin ni vegapunk,
-- robin_app no puede leer franky ni vegapunk, y vegapunk_app no puede
-- leer los datos de negocio de Franky ni de Robin.
