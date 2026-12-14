-- Alcance/permisos por usuario (para perfiles no-master)
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS alcance_json TEXT;
