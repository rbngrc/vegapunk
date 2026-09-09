-- Flyway Migration
-- Purpose: Crear tabla de proveedores

CREATE TABLE proveedores (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    tipo_documento VARCHAR(20) NOT NULL DEFAULT 'NIF',
    numero_documento VARCHAR(50) NOT NULL,
    direccion VARCHAR(255),
    telefono VARCHAR(50),
    email VARCHAR(255),
    pais_origen VARCHAR(100) NOT NULL,
    region_origen VARCHAR(100),
    activo BOOLEAN DEFAULT true,
    fecha_creacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
