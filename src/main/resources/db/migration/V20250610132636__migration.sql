-- Flyway VFS Migration
-- Migration: V<el_timestamp_que_se_haya_generado>_migration.sql
-- Created at: <la_fecha_y_hora_de_creacion>

-- Purpose: add_catastro_details_to_parcelas


-- Uncomment and modify for CREATE TABLE:
/*
...
*/


-- Uncomment and modify for ALTER TABLE:

ALTER TABLE parcelas
    ADD COLUMN referencia_catastral VARCHAR(20) NULL,
    ADD COLUMN area_metros_cuadrados NUMERIC(12, 2) NULL;

-- Añadimos una restricción de unicidad a la referencia catastral para evitar duplicados.
-- Se permite que sea NULL para las parcelas que se creen manualmente sin referencia.
ALTER TABLE parcelas
    ADD CONSTRAINT uq_parcelas_referencia_catastral UNIQUE (referencia_catastral);


-- Uncomment and modify for INSERT DATA:
/*
...
*/


-- Add your migration SQL statements below this line:
COMMENT ON COLUMN parcelas.referencia_catastral IS 'Referencia Catastral oficial de 20 caracteres.';
COMMENT ON COLUMN parcelas.area_metros_cuadrados IS 'Superficie oficial de la parcela en metros cuadrados, obtenida del Catastro.';