-- Flyway Migration
-- Purpose: Crear tabla de camioneros

CREATE TABLE camioneros (
    dni VARCHAR(15) PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellidos VARCHAR(200) NOT NULL,
    telefono VARCHAR(20),
    email VARCHAR(200),
    numero_carnet VARCHAR(50),
    activo BOOLEAN DEFAULT true,
    fecha_creacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
