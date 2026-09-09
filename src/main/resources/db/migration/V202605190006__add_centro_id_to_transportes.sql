-- Flyway Migration
-- Purpose: Añadir FK a centros en transportes

ALTER TABLE transportes ADD COLUMN centro_id BIGINT REFERENCES centros(id);
CREATE INDEX idx_transportes_centro ON transportes(centro_id);
