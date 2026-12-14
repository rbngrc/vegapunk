# Seguridad de Vegapunk

Auditoria: 2026-12-02. Alcance: identidad, autorizacion, tokens, base de datos y
despliegue. No se han modificado contratos REST ni datos.

Actualizacion: 2026-12-14, entrega Egghead (fases 0-2). Se cerro el hallazgo 1,
se anadio el rol de plataforma `EGGHEAD_ADMIN` y la politica de autorizacion
rol + app. Ver "Corregido el 2026-12-14".

## Verificacion realizada

- `mvn test`: **94 tests OK** (2026-12-14) / 11 tests OK (2026-12-02).
- Revision estatica de controladores, servicios, migraciones, scripts SQL,
  Dockerfiles y compose.
- **No verificado en ejecucion**: PostgreSQL, Docker, Flyway real, roles/GRANT y
  permisos efectivos. En este entorno no hay Docker ni `psql`. Los scripts de
  `deploy/sql` son plantillas y no se han ejecutado.

## Hallazgos criticos

### 1. `/api/v1/usuarios` sin autenticacion — RESUELTO (2026-12-14)

`UsuarioController` exponia listar, crear, actualizar y borrar usuarios sin
comprobar token: un cliente anonimo podia crear un usuario con rol
`ROBIN_MASTER` o `ADMIN_GENERAL`.

Resolucion: todos los endpoints administrativos exigen sesion
(`AuthTokenFilter` + `SesionInterceptor`, 401 sin token) y la autorizacion
comprueba rol **y** app dentro del servicio (403 si no alcanza el recurso):

- `EGGHEAD_ADMIN` de `app=EGGHEAD` es la plataforma: alcance completo del
  ecosistema, unicamente sobre las operaciones administrativas expresamente
  autorizadas (`/api/v1/usuarios`, `/api/v1/admin/**`, `/api/v1/roles`).
- `ADMIN_GENERAL` de `app=FRANKY` gestiona solo usuarios `app=FRANKY`.
- `ROBIN_MASTER` de `app=ROBIN` gestiona solo usuarios `app=ROBIN`.
- Ningun rol por si solo habilita nada: se evalua siempre la combinacion
  rol + app de la sesion.
- `GET /api/v1/usuarios` conserva su contrato historico (lista plana); la
  paginacion vive en el endpoint nuevo `GET /api/v1/admin/usuarios`.
- El filtro de sesion falla cerrado: cualquier endpoint nuevo bajo
  `/api/v1/usuarios`, `/roles`, `/admin` o `/auditoria` exige sesion aunque
  se olvide la anotacion.

Tests: `UsuarioControllerTest` (27), `UsuarioAdminControllerTest` (15),
`RolControllerTest` (11) y `EstadoEcosistemaControllerTest` (10) cubren 401,
403 y no-crossover.

### 2. Credenciales semilla

Las migraciones `V202610060001__create_usuarios.sql` y
`V202611160010__seed_robin_admin.sql` insertan cuentas con un hash SHA-256
debil y una contrasena por defecto. Todas las cuentas semilla comparten el
mismo hash. No se puede editar una migracion ya aplicada sin romper el checksum.

Remediacion (manual, no ejecutada): `deploy/sql/03_rotate_seed_credentials.sql.example`.
Crear primero un administrador nuevo con un hash fuerte, verificar el login y
despues desactivar las cuentas semilla. No desactivar la ultima cuenta
administradora.

### 3. Hash de contrasenas SHA-256 sin sal

`AuthService` y `UsuarioApplicationService` calculan SHA-256 y Base64. Es
vulnerable a tablas arcoiris y fuerza bruta offline.

Plan recomendado (requiere decision):

1. Anadir `spring-security-crypto` (BCrypt/Argon2), sin criptografia propia.
2. Guardar el formato con prefijo, p. ej. `{bcrypt}$2a$...`.
3. En login, si el hash es legacy SHA-256 y la contrasena es correcta, rehash
   inmediato a BCrypt.
4. Mantener compatibilidad de lectura durante la transicion; no invalidar a todos
   los usuarios de golpe.
5. Anadir tests de verificacion legacy, rehash y login posterior.

### 4. Sin proteccion de fuerza bruta

`POST /api/v1/auth/login` no tiene rate limit ni bloqueo. Implementar al menos
en el reverse proxy (nginx `limit_req`) y, si se necesita por cuenta, en la
aplicacion. Umbrales y politica de bloqueo: decision pendiente.

### 5. Tokens en claro y sin rotacion

`auth_tokens` guarda el token opaco en claro, con caducidad de 12 h y logout que
lo revoca. Una copia de la BD permite usar los tokens activos. Plan: guardar
SHA-256 del token, buscar por hash y rotar al cambiar contrasena. Decidir si se
invalida a todos los usuarios al desplegar o se hace ventana dual.

### 6. Aislamiento de BD en el perfil por defecto

El perfil por defecto usa PostgreSQL en `public` con el usuario `postgres`.
Franky y Vegapunk comparten schema y credenciales, por lo que Franky puede leer
`usuarios`. El perfil `postgres` usa `vegapunk_app` y el schema `vegapunk`, pero
solo es seguro si se ejecutan `01_schemas_and_roles.sql` y la migracion de datos.

Produccion debe arrancar con `--spring.profiles.active=postgres` (los
Dockerfiles ya lo fuerzan). `mvn spring-boot:run` sin perfil **no** es un
despliegue aislado.

### 7. Flyway y migraciones

- `ignore-migration-patterns=*:missing` se mantiene **solo** en el perfil legacy
  `public`. Puede ocultar una migracion borrada por error. El perfil `postgres`
  ya no lo usa.
- Se elimino `out-of-order=true` del perfil `postgres`.
- En bases migradas desde `public`, el schema no esta vacio y el historial nuevo
  esta vacio: hay que hacer un baseline explicito **solo despues** de verificar
  que todas las tablas/columnas coinciden. Ver
  `deploy/sql/02_move_tables_to_schemas.sql.example`.
- La opcion mas segura si la base antigua esta por detras es copiar datos a un
  schema creado desde cero por Flyway (opcion B del script), no mover tablas.

## Corregido en esta auditoria

- `AuthService.usuarioPorToken`: el token solo vale para la `app` del usuario que
  lo genero. Test nuevo.
- `AuthController`: `Cache-Control: no-store` en login, me y logout. Test nuevo.
- Perfil `postgres`: se fijan explicitamente `out-of-order=false` y
  `ignore-migration-patterns=` porque las propiedades del perfil se suman a las
  del `application.properties` legacy. Sin ese override, el perfil `postgres`
  heredaba los ajustes peligrosos. Test `FlywayProfilePropertiesTest`.
- Perfil legacy `public`: comentario de advertencia; se conserva por compatibilidad.
- `deploy/sql/01_schemas_and_roles.sql`: nota para re-ejecutar tras mover tablas
  y transferir propiedad.
- `deploy/sql/02_move_tables_to_schemas.sql.example`: reescrito con preflight,
  transferencia de propiedad, grants, baseline, verificacion de aislamiento y
  rollback. **No ejecutado** (sin PostgreSQL).
- `deploy/sql/02_roles_passwords.sh`: los secretos se leen con `\getenv` y se
  citan con `:'pwd'`; antes se interpolaban en SQL y se veian en la linea de
  comandos.
- Dockerfiles: ejecucion como usuario no root.
- `deploy/docker-compose.yml`: PostgreSQL solo en `127.0.0.1:5432`, no expuesto a
  Internet.

## Corregido el 2026-12-14 (entrega Egghead, fases 0-2)

- Hallazgo 1 cerrado: sesion obligatoria + autorizacion rol + app (ver arriba).
- `UsuarioRequest`: validacion por grupos `Creacion`/`Actualizacion` con
  `@Valid`; un password nulo o corto responde 400, no 500.
- `Usuario`: prohibido autodesactivarse o autoborrarse; un administrador no
  puede ni desactivarse ni borrarse a si mismo (guardas anti-bloqueo).
- `PasswordHasher`: calculo y comparacion de hash en un unico componente
  (antes duplicado en `AuthService` y `UsuarioApplicationService`) con la
  politica de longitud compartida. El esquema sigue siendo SHA-256 sin sal
  (hallazgo 3, pendiente de decision).
- `ApiExceptionHandler`: manejo de 403 (`AutorizacionDenegadaException`) y de
  `ConstraintViolationException` como 400. Los mensajes de error no se
  propagan con `Map.of` sin comprobar nulos.
- Bootstrap de la primera cuenta: `BootstrapAdminService` +
  `BootstrapAdminRunner` (`--egghead.bootstrap=true`). Lee la contrasena de
  `EGGHEAD_BOOTSTRAP_PASSWORD` o de la consola, nunca de argumentos ni del
  repositorio; rechaza claves de longitud invalida, predecibles o iguales al
  usuario; y **queda cerrado tras el primer uso** porque se niega a crear un
  segundo administrador. Sin credenciales por defecto en ningun sitio.
- `AuthTokenJpaRepository.revocarTodasDe`: anadido `@Modifying` con
  `flushAutomatically`. Sin el, la limpieza de sesion descartaba cambios
  pendientes de otras tablas (la contrasena recien cambiada no se guardaba).
- `EstadoEcosistemaService`: las comprobaciones de salud son reales. Un 401
  en la sonda de base de datos se clasifica `NO_VERIFICADA` / `DEGRADADO`,
  nunca `UP`. El estado solo lo consulta la plataforma.

## Riesgos menores (no bloqueantes)

- `LoginRequest` sin `app` se interpreta como `FRANKY` por compatibilidad. Los
  frontends siempre envian `app`; considerar exigirlo en una version futura.
- `AuthController` acepta el token sin el prefijo `Bearer` (es tolerante). No es
  un fallo explotable, pero conviene endurecerlo cuando todos los clientes usen
  el formato estandar.
- `auth_tokens.usuario_id` no tiene indice propio; la tabla es pequena, pero un
  indice ayudaria a la limpieza/consulta por usuario.
- La comparacion de hashes usa `String.equals` (no constante en tiempo). El
  riesgo es bajo frente al SHA-256 sin sal, pero se corrige al migrar.

## Decisiones pendientes

1. Algoritmo de hash (BCrypt vs Argon2) y ventana de transicion.
2. Umbrales de rate limit y bloqueo de cuenta.
3. Hash de tokens en reposo y politica de invalidacion.
4. Confirmar que el perfil `postgres` es obligatorio en todos los despliegues.
5. Validar los scripts SQL en staging antes de produccion.
6. Aplicar `deploy/sql/04_egghead_monitor.sql` para que la monitorizacion pueda
   leer los historiales de Franky y Robin. **Requiere aprobacion explicita**:
   crea el rol `egghead_monitor` y amplia permisos. El script esta preparado
   (solo `SELECT` sobre las dos tablas de historial, password fuera del
   repositorio) y el codigo ya acepta la fuente secundaria de solo lectura,
   apagada por defecto (`egghead.monitor.db.enabled=false`); **no se ha
   ejecutado**. Hasta su aplicacion y activacion, el dashboard muestra
   `SIN_PERMISO`/`NO_DISPONIBLE` en esas dos aplicaciones.
7. Ejecutar el bootstrap del primer `EGGHEAD_ADMIN` (y del primer
   `ROBIN_MASTER` para recuperar el acceso a Robin) sobre la base real.
   Tambien requiere aprobacion.

## Referencias

- `ARCHITECTURE.md`
- `deploy/sql/01_schemas_and_roles.sql`
- `deploy/sql/02_move_tables_to_schemas.sql.example`
- `deploy/sql/03_rotate_seed_credentials.sql.example`
