-- Flyway Migration
-- Purpose: Crear tabla de transportes

CREATE TABLE transportes (
    id BIGSERIAL PRIMARY KEY,
    parcela_id UUID NOT NULL REFERENCES parcelas(id),
    camion_matricula VARCHAR(20) NOT NULL REFERENCES camiones(matricula),
    camionero_dni VARCHAR(15) NOT NULL REFERENCES camioneros(dni),
    fecha_carga DATE NOT NULL,
    toneladas_cargadas NUMERIC(8,2),
    tipo_madera VARCHAR(50),
    destino VARCHAR(255),
    eudr_cumplimiento BOOLEAN DEFAULT false,
    codigo_trazabilidad VARCHAR(100) NOT NULL UNIQUE,
    fecha_creacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_transportes_parcela ON transportes(parcela_id);
CREATE INDEX idx_transportes_camion ON transportes(camion_matricula);
CREATE INDEX idx_transportes_camionero ON transportes(camionero_dni);
