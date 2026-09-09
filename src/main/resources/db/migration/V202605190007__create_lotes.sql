CREATE TABLE lotes (
    id                      UUID PRIMARY KEY,
    parcela_id              UUID NOT NULL REFERENCES parcelas(id) ON DELETE CASCADE,
    nombre                  VARCHAR(255) NOT NULL,
    especie                 VARCHAR(255),
    superficie_hectareas    NUMERIC(10, 2),
    fecha_plantacion        DATE,
    fecha_creacion          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    fecha_actualizacion     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_lotes_parcela_id ON lotes(parcela_id);
