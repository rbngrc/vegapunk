-- Auth compartido: app por usuario, tokens en BD, perfiles Robin
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS app VARCHAR(20) NOT NULL DEFAULT 'FRANKY';

-- username/email únicos por app (no crossover)
ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS usuarios_username_key;
ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS usuarios_email_key;
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_usuarios_username_app') THEN
    ALTER TABLE usuarios ADD CONSTRAINT uk_usuarios_username_app UNIQUE (username, app);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_usuarios_email_app') THEN
    ALTER TABLE usuarios ADD CONSTRAINT uk_usuarios_email_app UNIQUE (email, app);
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS auth_tokens (
  id BIGSERIAL PRIMARY KEY,
  token VARCHAR(128) NOT NULL UNIQUE,
  usuario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
  app VARCHAR(20) NOT NULL,
  creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expira_en TIMESTAMP NOT NULL,
  revocado BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_auth_tokens_token ON auth_tokens(token);
CREATE INDEX IF NOT EXISTS idx_auth_tokens_usuario ON auth_tokens(usuario_id);
