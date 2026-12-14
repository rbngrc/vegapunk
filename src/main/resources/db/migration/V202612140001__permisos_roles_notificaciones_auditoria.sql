-- =====================================================================
-- Egghead: permisos granulares, roles personalizados, asignaciones,
-- auditoria y notificaciones. Migracion ADITIVA.
--
-- No borra ni modifica usuarios, contrasenas ni asignaciones actuales:
-- la columna usuarios.rol/app sigue siendo el rol principal heredado y los
-- roles de sistema (enum Rol) se preservan tal cual. Las tablas nuevas
-- permiten ademas asignar roles personalizados por aplicacion, denegar
-- permisos concretos por usuario y registrar auditoria/notificaciones.
-- =====================================================================

CREATE TABLE IF NOT EXISTS permisos_catalogo (
    id BIGSERIAL PRIMARY KEY,
    app VARCHAR(20) NOT NULL,
    codigo VARCHAR(120) NOT NULL,
    recurso VARCHAR(80) NOT NULL,
    accion VARCHAR(40) NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    alcances_soportados VARCHAR(200) NOT NULL DEFAULT 'GLOBAL',
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_permiso_app_codigo UNIQUE (app, codigo)
);

CREATE TABLE IF NOT EXISTS roles_definicion (
    id BIGSERIAL PRIMARY KEY,
    app VARCHAR(20) NOT NULL,
    codigo VARCHAR(80) NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    sistema BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_rol_app_codigo UNIQUE (app, codigo)
);

CREATE TABLE IF NOT EXISTS rol_permisos (
    id BIGSERIAL PRIMARY KEY,
    rol_id BIGINT NOT NULL REFERENCES roles_definicion (id) ON DELETE CASCADE,
    permiso_id BIGINT NOT NULL REFERENCES permisos_catalogo (id) ON DELETE CASCADE,
    alcance VARCHAR(30) NOT NULL DEFAULT 'GLOBAL',
    CONSTRAINT uq_rol_permiso UNIQUE (rol_id, permiso_id)
);

CREATE TABLE IF NOT EXISTS usuario_roles (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
    rol_id BIGINT NOT NULL REFERENCES roles_definicion (id) ON DELETE CASCADE,
    CONSTRAINT uq_usuario_rol UNIQUE (usuario_id, rol_id)
);

CREATE TABLE IF NOT EXISTS usuario_permisos_denegados (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
    permiso_id BIGINT NOT NULL REFERENCES permisos_catalogo (id) ON DELETE CASCADE,
    CONSTRAINT uq_usuario_permiso_denegado UNIQUE (usuario_id, permiso_id)
);

CREATE TABLE IF NOT EXISTS auditoria_eventos (
    id BIGSERIAL PRIMARY KEY,
    momento TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actor_usuario_id BIGINT,
    actor_username VARCHAR(80),
    accion VARCHAR(80) NOT NULL,
    entidad VARCHAR(60) NOT NULL,
    entidad_id VARCHAR(80),
    app VARCHAR(20),
    detalle TEXT
);

CREATE INDEX IF NOT EXISTS idx_auditoria_momento ON auditoria_eventos (momento);
CREATE INDEX IF NOT EXISTS idx_auditoria_app ON auditoria_eventos (app, momento);

CREATE TABLE IF NOT EXISTS notif_destinatarios (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    nombre VARCHAR(150),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    es_principal BOOLEAN NOT NULL DEFAULT FALSE,
    verificacion_token_hash VARCHAR(128),
    verificacion_expira_en TIMESTAMP,
    verificado_en TIMESTAMP,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_notif_destinatario_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS notif_preferencias (
    id BIGSERIAL PRIMARY KEY,
    destinatario_id BIGINT NOT NULL REFERENCES notif_destinatarios (id) ON DELETE CASCADE,
    categoria VARCHAR(40) NOT NULL,
    severidad_minima VARCHAR(10) NOT NULL DEFAULT 'WARNING',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_notif_preferencia UNIQUE (destinatario_id, categoria)
);

CREATE TABLE IF NOT EXISTS notif_eventos (
    id BIGSERIAL PRIMARY KEY,
    momento TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    categoria VARCHAR(40) NOT NULL,
    tipo VARCHAR(80) NOT NULL,
    severidad VARCHAR(10) NOT NULL,
    app VARCHAR(20),
    titulo VARCHAR(250) NOT NULL,
    descripcion TEXT,
    actor VARCHAR(120),
    afectado VARCHAR(250),
    dedupe_clave VARCHAR(250)
);

CREATE INDEX IF NOT EXISTS idx_notif_eventos_dedupe ON notif_eventos (dedupe_clave, momento);

CREATE TABLE IF NOT EXISTS notif_envios (
    id BIGSERIAL PRIMARY KEY,
    evento_id BIGINT NOT NULL REFERENCES notif_eventos (id) ON DELETE CASCADE,
    destinatario_id BIGINT NOT NULL REFERENCES notif_destinatarios (id) ON DELETE CASCADE,
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    intentos INT NOT NULL DEFAULT 0,
    ultimo_error VARCHAR(500),
    proximo_intento_en TIMESTAMP,
    enviado_en TIMESTAMP,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_notif_envio_evento_dest UNIQUE (evento_id, destinatario_id)
);

CREATE INDEX IF NOT EXISTS idx_notif_envios_estado ON notif_envios (estado, proximo_intento_en);

-- ---------------------------------------------------------------------
-- Roles de sistema: los del enum Rol actual, protegidos (sistema = TRUE).
-- Sus capacidades NO cambian: siguen aplicandose por la politica rol+app
-- existente. Estan aqui para que la UI los muestre y los proteja.
-- ---------------------------------------------------------------------
INSERT INTO roles_definicion (app, codigo, nombre, sistema) VALUES
    ('EGGHEAD', 'EGGHEAD_ADMIN', 'Administrador de plataforma', TRUE),
    ('FRANKY', 'ADMIN_GENERAL', 'Administrador general', TRUE),
    ('FRANKY', 'ADMIN_CHOPOS', 'Administrador Chopos', TRUE),
    ('FRANKY', 'ADMIN_FORESTAL', 'Administrador forestal', TRUE),
    ('FRANKY', 'EMPRESA', 'Empresa', TRUE),
    ('FRANKY', 'CAMIONERO', 'Camionero', TRUE),
    ('FRANKY', 'AGENTE_FORESTAL_OPERARIO', 'Operario forestal', TRUE),
    ('ROBIN', 'ROBIN_EMPRESA', 'Empresa', TRUE),
    ('ROBIN', 'ROBIN_CONTRATANTE', 'Contratante', TRUE),
    ('ROBIN', 'ROBIN_DIRECCION_OBRA', 'Direccion de obra', TRUE),
    ('ROBIN', 'ROBIN_MASTER', 'Master', TRUE)
ON CONFLICT (app, codigo) DO NOTHING;

-- ---------------------------------------------------------------------
-- Catalogo inicial de permisos, derivado de los endpoints reales de cada
-- aplicacion (auditoria 2026-12-14). Alcance GLOBAL: no se declara ningun
-- alcance contextual que todavia no pueda aplicarse en datos (no existe
-- asignacion usuario-centro ni usuario-obra en Franky/Robin).
-- ---------------------------------------------------------------------
INSERT INTO permisos_catalogo (app, codigo, recurso, accion, nombre) VALUES
    -- Franky
    ('FRANKY','camiones.consultar','camiones','consultar','Camiones: consultar'),
    ('FRANKY','camiones.crear','camiones','crear','Camiones: crear'),
    ('FRANKY','camiones.modificar','camiones','modificar','Camiones: modificar'),
    ('FRANKY','camiones.eliminar','camiones','eliminar','Camiones: eliminar'),
    ('FRANKY','camioneros.consultar','camioneros','consultar','Camioneros: consultar'),
    ('FRANKY','camioneros.crear','camioneros','crear','Camioneros: crear'),
    ('FRANKY','camioneros.modificar','camioneros','modificar','Camioneros: modificar'),
    ('FRANKY','camioneros.eliminar','camioneros','eliminar','Camioneros: eliminar'),
    ('FRANKY','centros.consultar','centros','consultar','Centros: consultar'),
    ('FRANKY','centros.crear','centros','crear','Centros: crear'),
    ('FRANKY','centros.modificar','centros','modificar','Centros: modificar'),
    ('FRANKY','centros.eliminar','centros','eliminar','Centros: eliminar'),
    ('FRANKY','expedientes.consultar','expedientes','consultar','Expedientes: consultar'),
    ('FRANKY','expedientes.crear','expedientes','crear','Expedientes: crear'),
    ('FRANKY','expedientes.modificar','expedientes','modificar','Expedientes: modificar'),
    ('FRANKY','expedientes.eliminar','expedientes','eliminar','Expedientes: eliminar'),
    ('FRANKY','expedientes.licitacion_subir','expedientes','licitacion_subir','Expedientes: subir licitacion'),
    ('FRANKY','expedientes.licitacion_descargar','expedientes','licitacion_descargar','Expedientes: descargar licitacion'),
    ('FRANKY','lotes.consultar','lotes','consultar','Lotes: consultar'),
    ('FRANKY','lotes.crear','lotes','crear','Lotes: crear'),
    ('FRANKY','lotes.modificar','lotes','modificar','Lotes: modificar'),
    ('FRANKY','lotes.eliminar','lotes','eliminar','Lotes: eliminar'),
    ('FRANKY','parcelas.consultar','parcelas','consultar','Parcelas: consultar'),
    ('FRANKY','parcelas.crear','parcelas','crear','Parcelas: crear'),
    ('FRANKY','parcelas.modificar','parcelas','modificar','Parcelas: modificar'),
    ('FRANKY','parcelas.eliminar','parcelas','eliminar','Parcelas: eliminar'),
    ('FRANKY','parcelas.importar','parcelas','importar','Parcelas: importar (SIGPAC)'),
    ('FRANKY','transportes.consultar','transportes','consultar','Transportes: consultar'),
    ('FRANKY','transportes.crear','transportes','crear','Transportes: crear'),
    ('FRANKY','transportes.modificar','transportes','modificar','Transportes: modificar'),
    ('FRANKY','transportes.eliminar','transportes','eliminar','Transportes: eliminar'),
    ('FRANKY','transportes.recalcular_eudr','transportes','recalcular_eudr','Transportes: recalcular EUDR'),
    ('FRANKY','proveedores.consultar','proveedores','consultar','Proveedores: consultar'),
    ('FRANKY','proveedores.crear','proveedores','crear','Proveedores: crear'),
    ('FRANKY','proveedores.modificar','proveedores','modificar','Proveedores: modificar'),
    ('FRANKY','proveedores.eliminar','proveedores','eliminar','Proveedores: eliminar'),
    ('FRANKY','maquinaria.consultar','maquinaria','consultar','Maquinaria: consultar'),
    ('FRANKY','maquinaria.crear','maquinaria','crear','Maquinaria: crear'),
    ('FRANKY','maquinaria.modificar','maquinaria','modificar','Maquinaria: modificar'),
    ('FRANKY','maquinaria.eliminar','maquinaria','eliminar','Maquinaria: eliminar'),
    ('FRANKY','maquinaria_asignada.consultar','maquinaria_asignada','consultar','Maquinaria asignada: consultar'),
    ('FRANKY','maquinaria_asignada.asignar','maquinaria_asignada','asignar','Maquinaria asignada: asignar'),
    ('FRANKY','maquinaria_asignada.eliminar','maquinaria_asignada','eliminar','Maquinaria asignada: eliminar'),
    ('FRANKY','personal.consultar','personal','consultar','Personal: consultar'),
    ('FRANKY','personal.crear','personal','crear','Personal: crear'),
    ('FRANKY','personal.modificar','personal','modificar','Personal: modificar'),
    ('FRANKY','personal.eliminar','personal','eliminar','Personal: eliminar'),
    ('FRANKY','personal_asignado.consultar','personal_asignado','consultar','Personal asignado: consultar'),
    ('FRANKY','personal_asignado.asignar','personal_asignado','asignar','Personal asignado: asignar'),
    ('FRANKY','personal_asignado.eliminar','personal_asignado','eliminar','Personal asignado: eliminar'),
    ('FRANKY','sigpac.consultar','sigpac','consultar','SIGPAC/catastro: consultar'),
    ('FRANKY','ubicaciones.consultar','ubicaciones','consultar','Ubicaciones: consultar'),
    -- Robin
    ('ROBIN','presupuestos.consultar','presupuestos','consultar','Presupuestos: consultar'),
    ('ROBIN','presupuestos.crear','presupuestos','crear','Presupuestos: crear'),
    ('ROBIN','presupuestos.modificar','presupuestos','modificar','Presupuestos: modificar'),
    ('ROBIN','presupuestos.eliminar','presupuestos','eliminar','Presupuestos: eliminar'),
    ('ROBIN','presupuestos.importar','presupuestos','importar','Presupuestos: importar'),
    ('ROBIN','presupuestos.exportar','presupuestos','exportar','Presupuestos: exportar'),
    ('ROBIN','ejecuciones.consultar','ejecuciones','consultar','Ejecuciones: consultar'),
    ('ROBIN','ejecuciones.crear','ejecuciones','crear','Ejecuciones: crear'),
    ('ROBIN','ejecuciones.modificar','ejecuciones','modificar','Ejecuciones: modificar'),
    ('ROBIN','ejecuciones.eliminar','ejecuciones','eliminar','Ejecuciones: eliminar'),
    ('ROBIN','seguimiento.consultar','seguimiento','consultar','Seguimiento: consultar'),
    ('ROBIN','parametros.consultar','parametros','consultar','Parametros: consultar'),
    ('ROBIN','parametros.modificar','parametros','modificar','Parametros: modificar'),
    ('ROBIN','catalogo.consultar','catalogo','consultar','Catalogo: consultar'),
    ('ROBIN','catalogo.modificar','catalogo','modificar','Catalogo: modificar'),
    ('ROBIN','usuarios.gestionar','usuarios','gestionar','Usuarios Robin: gestionar'),
    -- Egghead
    ('EGGHEAD','usuarios.gestionar','usuarios','gestionar','Usuarios: gestionar'),
    ('EGGHEAD','roles.gestionar','roles','gestionar','Roles: gestionar'),
    ('EGGHEAD','permisos.gestionar','permisos','gestionar','Permisos: gestionar'),
    ('EGGHEAD','accesos.gestionar','accesos','gestionar','Accesos: gestionar'),
    ('EGGHEAD','notificaciones.gestionar','notificaciones','gestionar','Notificaciones: gestionar'),
    ('EGGHEAD','auditoria.consultar','auditoria','consultar','Auditoria: consultar'),
    ('EGGHEAD','monitorizacion.consultar','monitorizacion','consultar','Monitorizacion: consultar')
ON CONFLICT (app, codigo) DO NOTHING;
