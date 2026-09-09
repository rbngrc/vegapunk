-- Flyway Migration
-- Fix NUMERIC -> DOUBLE PRECISION to match JPA Double fields

ALTER TABLE camiones ALTER COLUMN capacidad_toneladas TYPE DOUBLE PRECISION;
ALTER TABLE camiones ALTER COLUMN tara TYPE DOUBLE PRECISION;
ALTER TABLE transportes ALTER COLUMN toneladas_cargadas TYPE DOUBLE PRECISION;
