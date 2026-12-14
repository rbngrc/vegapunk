CREATE TABLE usuarios (
  id BIGSERIAL PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  email VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(128) NOT NULL,
  nombre VARCHAR(100),
  apellidos VARCHAR(150),
  rol VARCHAR(50) NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO usuarios (username, email, password_hash, nombre, apellidos, rol, activo)
VALUES
  ('admin', 'admin@franky.local', 'jGl25bVBBBW96Qi9Te4V37Fnqchz/Eu4qB9vKrRIqRg=', 'Admin', 'General', 'ADMIN_GENERAL', TRUE),
  ('adminchopos', 'chopos@franky.local', 'jGl25bVBBBW96Qi9Te4V37Fnqchz/Eu4qB9vKrRIqRg=', 'Admin', 'Chopos', 'ADMIN_CHOPOS', TRUE),
  ('adminforestal', 'forestal@franky.local', 'jGl25bVBBBW96Qi9Te4V37Fnqchz/Eu4qB9vKrRIqRg=', 'Admin', 'Forestal', 'ADMIN_FORESTAL', TRUE),
  ('empresa', 'empresa@franky.local', 'jGl25bVBBBW96Qi9Te4V37Fnqchz/Eu4qB9vKrRIqRg=', 'Empresa', '', 'EMPRESA', TRUE),
  ('camionero', 'camionero@franky.local', 'jGl25bVBBBW96Qi9Te4V37Fnqchz/Eu4qB9vKrRIqRg=', 'Camionero', '', 'CAMIONERO', TRUE),
  ('agente', 'agente@franky.local', 'jGl25bVBBBW96Qi9Te4V37Fnqchz/Eu4qB9vKrRIqRg=', 'Agente', 'Forestal', 'AGENTE_FORESTAL_OPERARIO', TRUE);

COMMENT ON TABLE usuarios IS 'Usuarios y roles del sistema';
