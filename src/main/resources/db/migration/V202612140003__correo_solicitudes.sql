-- =====================================================================
-- Fase 2 del servicio central de correo: solicitudes multiaplicacion.
-- Migracion exclusivamente ADITIVA.
--
-- - correo_solicitudes: una solicitud de una aplicacion (origen_app sale de
--   su credencial tecnica validada, nunca del body), con idempotencia unica
--   por (origen_app, clave) y hash de contenido para detectar reutilizacion
--   de la clave con otro contenido (409).
-- - notif_envios gana destinatario_email (copia literal del destinatario de
--   la solicitud) y destinatario_id pasa a ser nullable: los envios de
--   solicitudes no son destinatarios de plataforma. Los envios internos
--   existentes no cambian (destinatario_id sigue informado).
-- =====================================================================

CREATE TABLE IF NOT EXISTS correo_solicitudes (
    id BIGSERIAL PRIMARY KEY,
    origen_app VARCHAR(20) NOT NULL,
    plantilla_codigo VARCHAR(120) NOT NULL,
    destinatarios_json TEXT NOT NULL,
    variables_json TEXT NOT NULL DEFAULT '{}',
    clave_idempotencia VARCHAR(120) NOT NULL,
    contenido_hash VARCHAR(128) NOT NULL,
    evento_id BIGINT REFERENCES notif_eventos (id),
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_correo_solicitud_idempotencia UNIQUE (origen_app, clave_idempotencia)
);

CREATE INDEX IF NOT EXISTS idx_correo_solicitudes_origen ON correo_solicitudes (origen_app, creado_en);

ALTER TABLE notif_envios ADD COLUMN IF NOT EXISTS destinatario_email VARCHAR(254);
ALTER TABLE notif_envios ALTER COLUMN destinatario_id DROP NOT NULL;
