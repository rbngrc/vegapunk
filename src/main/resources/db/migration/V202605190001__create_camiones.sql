-- Flyway Migration
-- Purpose: Crear tabla de camiones

CREATE TABLE camiones (
    matricula VARCHAR(20) PRIMARY KEY,
    marca VARCHAR(100) NOT NULL,
    modelo VARCHAR(100) NOT NULL,
    capacidad_toneladas NUMERIC(8,2),
    tara NUMERIC(8,2),
    activo BOOLEAN DEFAULT true,
    fecha_creacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
