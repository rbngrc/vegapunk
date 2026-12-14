-- =====================================================================
-- Egghead (fase 5): rol de SOLO LECTURA para monitorizar historiales Flyway
-- =====================================================================
--
-- ESTADO: PREPARADO, NO EJECUTADO.
--
-- Aplicarlo amplia permisos (crea un rol con LOGIN capaz de leer los
-- historiales de Franky y Robin), por lo que requiere APROBACION EXPLICITA.
-- No ejecutar este script hasta tenerla. Sin el, Egghead declara esos dos
-- historiales como SIN_PERMISO / NO_DISPONIBLE en el dashboard, sin inventar
-- datos.
--
-- Que hace (idempotente, no mueve ni borra datos):
--   1. Crea el rol `egghead_monitor` (LOGIN, sin password en este fichero).
--   2. Le da USAGE sobre los schemas `franky` y `robin`.
--   3. Le da SELECT solo sobre las tablas de historial Flyway de Franky y
--      de Robin, si existen en el momento de ejecucion.
--
-- Que NO hace:
--   - No concede acceso a ninguna otra tabla (ni usuarios, ni negocio).
--   - No concede INSERT/UPDATE/DELETE, ni CREATE, ni permisos sobre secuencias.
--   - No toca el schema ni el historial propios de Vegapunk: esos los lee
--     Vegapunk con su rol `vegapunk_app` habitual.
--
-- Password (fuera del repositorio, como en 02_roles_passwords.sh):
--   ALTER ROLE egghead_monitor PASSWORD '<secreto guardado en el almacen seguro>';
--   Con psql y variable de entorno, sin dejarla en la linea de comandos:
--     \set pwd `echo $EGGHEAD_MONITOR_DB_PASSWORD`
--     ALTER ROLE egghead_monitor PASSWORD :'pwd';
--
-- Activacion en Vegapunk (solo tras aplicar este script):
--   EGGHEAD_MONITOR_DB_ENABLED=true
--   EGGHEAD_MONITOR_DB_USERNAME=egghead_monitor
--   EGGHEAD_MONITOR_DB_PASSWORD=<mismo secreto>
-- Si url/username/password se dejan vacios se reutilizan los de
-- spring.datasource.* (mismo servidor PostgreSQL).
--
-- Reversion:
--   REVOKE SELECT ON franky.flyway_schema_history_franky FROM egghead_monitor;
--   REVOKE SELECT ON robin.flyway_schema_history_robin  FROM egghead_monitor;
--   REVOKE USAGE ON SCHEMA franky, robin FROM egghead_monitor;
--   DROP ROLE egghead_monitor;
--
-- Ejecutar como superusuario de PostgreSQL (necesario para crear roles).
-- =====================================================================

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'egghead_monitor') THEN
        CREATE ROLE egghead_monitor LOGIN;
    END IF;
END
$$;

-- Parte de cero: ningun otro permiso implicito sobre estos schemas.
REVOKE ALL ON SCHEMA franky FROM egghead_monitor;
REVOKE ALL ON SCHEMA robin FROM egghead_monitor;

GRANT USAGE ON SCHEMA franky TO egghead_monitor;
GRANT USAGE ON SCHEMA robin TO egghead_monitor;

-- SELECT acotado a las dos tablas de historial. Si una aplicacion aun no ha
-- ejecutado Flyway, su tabla no existe y no se concede nada (el dashboard
-- respondera NO_DISPONIBLE en lugar de inventar recuentos).
DO $$
BEGIN
    IF to_regclass('franky.flyway_schema_history_franky') IS NOT NULL THEN
        GRANT SELECT ON franky.flyway_schema_history_franky TO egghead_monitor;
    END IF;

    IF to_regclass('robin.flyway_schema_history_robin') IS NOT NULL THEN
        GRANT SELECT ON robin.flyway_schema_history_robin TO egghead_monitor;
    END IF;
END
$$;

-- Verificacion (solo lectura de catalogos). Esperado tras aplicar el script
-- como egghead_monitor: puede_leer = true en ambas filas existentes.
SELECT 'franky' AS historial,
       has_table_privilege('egghead_monitor',
           'franky.flyway_schema_history_franky', 'SELECT') AS puede_leer
WHERE to_regclass('franky.flyway_schema_history_franky') IS NOT NULL
UNION ALL
SELECT 'robin' AS historial,
       has_table_privilege('egghead_monitor',
           'robin.flyway_schema_history_robin', 'SELECT') AS puede_leer
WHERE to_regclass('robin.flyway_schema_history_robin') IS NOT NULL;
