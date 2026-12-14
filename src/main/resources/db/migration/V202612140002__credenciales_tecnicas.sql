-- =====================================================================
-- Fase 1 del servicio central de correo: credenciales tecnicas de las
-- aplicaciones (autenticacion servicio-a-servicio, independiente de las
-- sesiones de usuario). Migracion exclusivamente ADITIVA.
--
-- No crea ninguna credencial ni ningun secreto conocido: las filas nacen
-- solo cuando un administrador de plataforma las crea desde Egghead, y el
-- secreto en claro se muestra una unica vez (en BD solo su hash SHA-256).
-- =====================================================================

CREATE TABLE IF NOT EXISTS credenciales_tecnicas (
    id BIGSERIAL PRIMARY KEY,
    app VARCHAR(20) NOT NULL,
    identificador VARCHAR(80) NOT NULL,
    secreto_hash VARCHAR(128) NOT NULL,
    ambitos VARCHAR(300) NOT NULL DEFAULT '',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    revocado_en TIMESTAMP,
    creado_por_usuario_id BIGINT,
    creado_por_username VARCHAR(80),
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expira_en TIMESTAMP,
    ultimo_uso_en TIMESTAMP,
    CONSTRAINT uq_credencial_identificador UNIQUE (identificador)
);

CREATE INDEX IF NOT EXISTS idx_credenciales_app ON credenciales_tecnicas (app);
