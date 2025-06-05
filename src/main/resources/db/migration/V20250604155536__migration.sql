-- Flyway VFS Migration
-- Migration: V20250604161500_migration.sql
-- Created at: <Fecha y hora de creación>

-- Purpose: Crear la tabla inicial de parcelas
CREATE TABLE parcelas (
    id UUID PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    geolocalizacion GEOMETRY(Geometry, 4326) NULL,
    fecha_creacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_parcelas_geolocalizacion ON parcelas USING GIST (geolocalizacion);
