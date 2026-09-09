CREATE TABLE maquinaria_asignada (
    id UUID PRIMARY KEY,
    parcela_id UUID NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    tipo VARCHAR(255),
    horas NUMERIC(10, 2),
    coste_hora NUMERIC(10, 2),
    fecha DATE NOT NULL,
    CONSTRAINT fk_maquinaria_parcela FOREIGN KEY (parcela_id) REFERENCES parcelas(id) ON DELETE CASCADE
);
