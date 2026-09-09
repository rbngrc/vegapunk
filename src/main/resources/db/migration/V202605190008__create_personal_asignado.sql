CREATE TABLE personal_asignado (
    id UUID PRIMARY KEY,
    parcela_id UUID NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    rol VARCHAR(255),
    jornadas NUMERIC(10, 2),
    coste_jornada NUMERIC(10, 2),
    fecha DATE NOT NULL,
    CONSTRAINT fk_personal_parcela FOREIGN KEY (parcela_id) REFERENCES parcelas(id) ON DELETE CASCADE
);
