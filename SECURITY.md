# Seguridad de Vegapunk

Auditoria: 2026-12-02. Alcance: identidad, autorizacion, tokens, base de datos y
despliegue. No se han modificado contratos REST ni datos.

## Verificacion realizada

- `mvn test`: **11 tests OK** (incluye tests nuevos de vinculacion token-app,
  `Cache-Control` y herencia de propiedades Flyway del perfil `postgres`).
- Revision estatica de controladores, servicios, migraciones, scripts SQL,
  Dockerfiles y compose.
- **No verificado en ejecucion**: PostgreSQL, Docker, Flyway real, roles/GRANT y
  permisos efectivos. En este entorno no hay Docker ni `psql`. Los scripts de
  `deploy/sql` son plantillas y no se han ejecutado.

## Hallazgos criticos

### 1. `/api/v1/usuarios` sin autenticacion

`UsuarioController` expone listar, crear, actualizar y borrar usuarios sin
comprobar token. Un cliente anonimo puede crear un usuario con rol
`ROBIN_MASTER` o `ADMIN_GENERAL`.

No se ha impuesto una politica de roles porque no esta definida. Propuesta para
decidir antes de implementar:

- Exigir `Authorization: Bearer` valido contra `/api/v1/auth/me`.
- Permitir gestion solo a `ROBIN_MASTER` para usuarios `app=ROBIN` y a
  `ADMIN_GENERAL` para usuarios `app=FRANKY`.
- Impedir que un administrador de una app gestione usuarios de la otra.
- Si se necesita administracion cruzada, crear un rol de plataforma explicito;
  no reutilizar `ADMIN_GENERAL` para Robin.
- Anadir tests 401/403 y de no-crossover.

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

## Riesgos menores (no bloqueantes)

- `LoginRequest` sin `app` se interpreta como `FRANKY` por compatibilidad. Los
  frontends siempre envian `app`; considerar exigirlo en una version futura.
- `AuthController` acepta el token sin el prefijo `Bearer` (es tolerante). No es
  un fallo explotable, pero conviene endurecerlo cuando todos los clientes usen
  el formato estandar.
- `UsuarioRequest` no tiene validacion (`@Valid`/anotaciones): un `password` nulo
  produce un 500 en lugar de un 400.
- `auth_tokens.usuario_id` no tiene indice propio; la tabla es pequena, pero un
  indice ayudaria a la limpieza/consulta por usuario.
- El calculo SHA-256 esta duplicado en `AuthService` y
  `UsuarioApplicationService`; al migrar el hash, extraer un unico componente.
- La comparacion de hashes usa `String.equals` (no constante en tiempo). El
  riesgo es bajo frente al SHA-256 sin sal, pero se corrige al migrar.

## Decisiones pendientes

1. Politica de roles para `/api/v1/usuarios` (incluido si hay admin cruzado).
2. Algoritmo de hash (BCrypt vs Argon2) y ventana de transicion.
3. Umbrales de rate limit y bloqueo de cuenta.
4. Hash de tokens en reposo y politica de invalidacion.
5. Confirmar que el perfil `postgres` es obligatorio en todos los despliegues.
6. Validar los scripts SQL en staging antes de produccion.

## Referencias

- `ARCHITECTURE.md`
- `deploy/sql/01_schemas_and_roles.sql`
- `deploy/sql/02_move_tables_to_schemas.sql.example`
- `deploy/sql/03_rotate_seed_credentials.sql.example`
