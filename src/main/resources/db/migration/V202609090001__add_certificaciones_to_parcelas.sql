ALTER TABLE parcelas
    ADD COLUMN deforestacion_ok BOOLEAN NULL,
    ADD COLUMN produccion_legal_ok BOOLEAN NULL,
    ADD COLUMN certificacion_pefc BOOLEAN NULL,
    ADD COLUMN codigo_certificacion_pefc VARCHAR(100) NULL,
    ADD COLUMN fecha_auditoria_pefc DATE NULL,
    ADD COLUMN fecha_vencimiento_pefc DATE NULL,
    ADD COLUMN certificacion_sure BOOLEAN NULL,
    ADD COLUMN codigo_certificacion_sure VARCHAR(100) NULL,
    ADD COLUMN fecha_auditoria_sure DATE NULL,
    ADD COLUMN fecha_vencimiento_sure DATE NULL;
