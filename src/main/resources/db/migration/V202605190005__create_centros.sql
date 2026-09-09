-- Flyway Migration
-- Purpose: Crear tabla de centros (plantas, aserraderos, destinos)

CREATE TABLE centros (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(200) NOT NULL,
    direccion VARCHAR(500),
    tipo VARCHAR(50) NOT NULL,
    latitud DOUBLE PRECISION,
    longitud DOUBLE PRECISION,
    activo BOOLEAN DEFAULT true,
    fecha_creacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_centros_tipo ON centros(tipo);
