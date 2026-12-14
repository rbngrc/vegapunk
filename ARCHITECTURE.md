# Arquitectura de Vegapunk

Vegapunk es la **plataforma comun** de identidad y servicios transversales. No contiene
reglas de negocio de Franky ni de Robin, ni entidades de sus dominios.

## Contexto (C4 nivel 1)

```mermaid
flowchart LR
    U1[Usuario de Franky] --> F[Franky<br/>trazabilidad de madera]
    U2[Usuario de Robin] --> R[Robin<br/>presupuestos y obras]
    F -->|login / me / logout| V[Vegapunk<br/>identidad y plataforma]
    R -->|login / me / logout| V
    F --> DBF[(PostgreSQL<br/>schema franky)]
    R --> DBR[(PostgreSQL<br/>schema robin)]
    V --> DBV[(PostgreSQL<br/>schema vegapunk)]
```

## Contenedores (C4 nivel 2)

| Contenedor | Puerto | Responsabilidad |
| --- | --- | --- |
| `vegapunk` (Spring Boot) | 8080 | Usuarios, aplicaciones, roles, tokens de acceso. |
| `franky-backend` (Spring Boot) | 8082 | Dominio de trazabilidad de madera. |
| `robin-backend` (Spring Boot) | 8081 | Dominio de presupuestos y seguimiento de obra. |
| PostgreSQL | 5432 | Schemas `vegapunk`, `franky` y `robin`. |

Cada backend se construye y despliega de forma independiente. El frontend de cada
producto se sirve desde su propio backend en produccion.

## Estructura interna de Vegapunk

```
src/main/java/com/somacyl/vegapunk/
  application/auth/          # Login, tokens, sesion y bootstrap de la 1a cuenta
  application/usuario/       # Casos de uso de usuarios y roles
  application/admin/         # Estado del ecosistema para el dashboard
  domain/model/usuario/      # Usuario, Rol, App
  domain/port/out/           # UsuarioRepository
  infrastructure/
    adapters/in/web/auth/    # /api/v1/auth
    adapters/in/web/         # /api/v1/usuarios, /api/v1/roles
    adapters/in/web/admin/   # /api/v1/admin (paginado y estado)
    adapters/out/persistence/# JPA de usuarios y tokens
    configuration/           # CORS, bootstrap y configuracion web
    security/                # Filtro e interceptor de sesion
```

## API de identidad

| Metodo | Ruta | Descripcion |
| --- | --- | --- |
| `POST` | `/api/v1/auth/login` | `{username,password,app}` -> token persistido en BD. |
| `GET` | `/api/v1/auth/me` | Valida `Authorization: Bearer <token>`. |
| `POST` | `/api/v1/auth/logout` | Revoca el token. |
| `GET/POST/PUT/DELETE` | `/api/v1/usuarios` | Gestion de usuarios (contrato historico: `GET` devuelve lista plana). |
| `POST` | `/api/v1/usuarios/{id}/password` | Cambia la contrasena y revoca sus sesiones. |
| `GET` | `/api/v1/usuarios/{id}/sesiones` | Ultimo acceso y sesiones activas, sin exponer tokens. |
| `GET` | `/api/v1/admin/usuarios` | Listado paginado y filtrado (`page`,`size`,`app`,`rol`,`activo`,`q`). |
| `GET` | `/api/v1/roles` | Catalogo de roles de la aplicacion de la sesion. |
| `GET` | `/api/v1/roles/{rol}/usuarios` | Usuarios con ese rol, dentro del alcance. |
| `GET` | `/api/v1/admin/status` | Estado real del ecosistema (solo plataforma). |

Todas las rutas de la tabla salvo `login` exigen `Authorization: Bearer`. El
prefijo se comprueba en `SesionInterceptor` (401 sin sesion) y el alcance en el
servicio (403 si la sesion no llega al recurso). La autorizacion evalua **rol y
app a la vez**; ver `SECURITY.md`.

`app` es `FRANKY`, `ROBIN` o `EGGHEAD`. Un usuario pertenece a una unica
aplicacion; no hay crossover de credenciales. Los roles de Franky son
`ADMIN_GENERAL`, `ADMIN_CHOPOS`, `ADMIN_FORESTAL`, `EMPRESA`, `CAMIONERO` y
`AGENTE_FORESTAL_OPERARIO`; los de Robin son `ROBIN_EMPRESA`,
`ROBIN_CONTRATANTE`, `ROBIN_DIRECCION_OBRA` y `ROBIN_MASTER`; la plataforma es
`EGGHEAD_ADMIN`.

### Bootstrap de la primera cuenta

No existe ningun usuario por defecto ni ningun endpoint abierto de alta. Para
crear el primer administrador se arranca una vez con:

```bash
set EGGHEAD_BOOTSTRAP_PASSWORD=...
mvn spring-boot:run -Dspring-boot.run.profiles=postgres -Dspring-boot.run.arguments=\
  "--egghead.bootstrap=true --egghead.bootstrap.username=admin --server.port=0"
```

La contrasena se lee de la variable de entorno o de la consola (nunca de
argumentos ni del repositorio), se valida su longitud y se rechazan las
predecibles. Creada la cuenta, el proceso se cierra solo; repetir la operacion
da error porque el bootstrap queda cerrado.

## Persistencia

- Schema `vegapunk`: `usuarios`, `auth_tokens` y `flyway_schema_history_vegapunk`.
- Migraciones propias en `src/main/resources/db/migration`.
- Perfil por defecto: PostgreSQL en `public` (compatibilidad con instalaciones
  existentes). **Sin aislamiento real**: usa el usuario `postgres` y comparte
  schema con Franky. No usar en produccion; ver `SECURITY.md`.
- Perfil `postgres`: schema `vegapunk`, credenciales por variables de entorno.
- `spring.flyway.ignore-migration-patterns=*:missing` se conserva **solo** en el
  perfil legacy `public` para que instalaciones antiguas sigan arrancando tras
  trasladar las migraciones de negocio. El perfil `postgres` fija
  explicitamente `ignore-migration-patterns=` y `out-of-order=false` para no
  heredar esos ajustes del perfil por defecto; usa un historial propio y falla si
  falta una migracion. Test: `FlywayProfilePropertiesTest`. Riesgo y
  procedimiento: `SECURITY.md` y
  `deploy/sql/02_move_tables_to_schemas.sql.example`.

Scripts de separacion: `deploy/sql/01_schemas_and_roles.sql` (schemas y permisos) y
`deploy/sql/02_move_tables_to_schemas.sql.example` (migracion manual, no automatica).

## Configuracion

| Variable | Uso |
| --- | --- |
| `VEGAPUNK_DB_URL` | JDBC de PostgreSQL. |
| `VEGAPUNK_DB_USER` | Usuario de BD (`vegapunk_app` en despliegue separado). |
| `VEGAPUNK_DB_PASSWORD` | Password, fuera del repositorio. |

Arranque local:

```bash
cd vegapunk
mvn spring-boot:run
```

Con schema separado:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

## Seguridad

Estado auditado (2026-12-02), cerrado el hallazgo critico el 2026-12-14. Detalle
y decisiones pendientes en `SECURITY.md`.

- **Sesion obligatoria** en `/api/v1/usuarios`, `/api/v1/roles` y
  `/api/v1/admin/**`: sin token valido se responde 401, y el filtro falla
  cerrado aunque se olvide la anotacion en un endpoint nuevo.
- **Autorizacion rol + app**: `EGGHEAD_ADMIN` (`app=EGGHEAD`) es la plataforma y
  solo accede a operaciones administrativas expresamente autorizadas;
  `ADMIN_GENERAL` solo gestiona usuarios de Franky y `ROBIN_MASTER` solo los de
  Robin. Se comprueba en el servicio, no solo en el enrutador (403).
- **Sin credenciales por defecto**: el alta de la primera cuenta es un
  procedimiento explicito de una sola vez (`--egghead.bootstrap`), sin endpoint
  abierto y sin claves en el codigo ni en el repositorio.
- Las cuentas semilla de `V202610060001` y `V202611160010` comparten un hash
  SHA-256 debil y una contrasena por defecto. Rotar/desactivar antes de exponer.
- Contrasenas con SHA-256 sin sal, sin limite de intentos y tokens opacos
  almacenados en claro (12 h). Plan de migracion en `SECURITY.md`.
- Las respuestas de login/me/logout llevan `Cache-Control: no-store`; un token
  solo es valido para la `app` del usuario que lo genero.

## Monitorizacion

`GET /api/v1/admin/status` (solo la plataforma) devuelve el estado real del
ecosistema. No se infiere la salud de un 401:

- **Proceso**: peticion a una ruta inexistente. Cualquier respuesta HTTP
  (404/405/401) significa que el proceso sirve; sin respuesta es `DOWN`.
- **Base de datos de cada aplicacion**: endpoint barato que consulta la BD.
  `200` -> `VERIFICADA`; `401/403` -> `NO_VERIFICADA` (nunca se da por buena la
  salud); `5xx` -> `ERROR`. Los tres estados se reflejan en `UP`/`DEGRADADO`.
- **PostgreSQL**: consulta JDBC directa (version y esquemas).
- **Migraciones**: se lee el historial Flyway de Vegapunk y se comparan los
  ficheros del classpath para contar pendientes. Los historiales de Franky y
  Robin solo son legibles con el rol `egghead_monitor`
  (`deploy/sql/04_egghead_monitor.sql`, **preparado y NO ejecutado**, pendiente
  de aprobacion explicita porque amplia permisos). El codigo ya soporta una
  fuente de datos secundaria de solo lectura (`monitorDataSource`, pool Hikari
  `readOnly`) que permanece **apagada por defecto**
  (`egghead.monitor.db.enabled=false`); sin ella, o sin el rol creado, se
  responde `SIN_PERMISO`/`NO_DISPONIBLE` en lugar de datos falsos. El rol solo
  recibe `SELECT` sobre esas dos tablas de historial, nunca sobre datos de
  negocio.

URLs y sondas en `application.properties` bajo `egghead.monitor.*`. Si la
secundaria se activa, sus credenciales llegan por `EGGHEAD_MONITOR_DB_*` (o
reutiliza las de `spring.datasource.*`) y su activacion exige haber aplicado
antes el script 04.

## Seguridad granular y notificaciones

Sobre el modelo heredado (un rol por usuario, `usuarios.rol`/`app`) se anade una
capa aditiva, sin tocar logins ni contratos:

- **Catalogo de permisos** (`permisos_catalogo`): cada aplicacion declara sus
  permisos `recurso.accion` (alta manual o `POST /api/v1/catalogo/permisos/sync`,
  idempotente y solo para su propia aplicacion o la plataforma). Cada permiso
  declara los alcances que la aplicacion puede aplicar; hoy todos son `GLOBAL`
  porque en Franky/Robin aun no existe asignacion usuario-centro/obra que
  aplicar en datos (extension identificada, no fingida).
- **Roles definidos** (`roles_definicion`, `rol_permisos`): los 11 roles del
  enum existen como roles de sistema protegidos (no editables ni eliminables;
  duplicables) y Egghead puede crear roles personalizados por aplicacion con
  permisos y alcance por permiso.
- **Asignaciones** (`usuario_roles`, `usuario_permisos_denegados`): un usuario
  solo puede tener roles de su propia aplicacion; una denegacion explicita
  gana siempre a cualquier rol. Los permisos efectivos se calculan en servidor
  (`PermisosEfectivosService`): nada se concede por omision y no viajan en el
  token (TTL 12 h), asi que retirar un rol surte efecto en la siguiente
  comprobacion.
- **Comprobacion en backends**: `GET /api/v1/auth/permisos?app=&codigo=` y el
  campo aditivo `permisos` de `GET /auth/me` dan a Franky/Robin el mecanismo
  para verificar permiso y alcance en su backend. **Pendiente de rollout**:
  hoy sus endpoints de negocio no validan token; activarlo exige que sus
  frontends envien `Authorization` en cada llamada (fase separada y verificada).
- **Auditoria** (`auditoria_eventos`, `GET /api/v1/auditoria`): altas y cambios
  de usuarios, roles, permisos, asignaciones y destinatarios, sin secretos.
- **Notificaciones**: eventos por categoria/severidad (USUARIOS,
  ROLES_PERMISOS, SEGURIDAD, PLATAFORMA, ADMINISTRACION; INFO..CRITICAL) con
  destinatarios administrables, verificacion por correo, preferencias por
  categoria, outbox persistente con reintentos y deduplicacion de 10 minutos.
  SMTP solo por entorno (`EGGHEAD_MAIL_*`); sin configurar, Vegapunk funciona
  igual y los envios quedan `NO_CONFIGURADO`. El correo nunca bloquea la
  operacion que lo origina.

## Limites deliberados

- Vegapunk **no** expone endpoints de negocio ni repositorios de Franky/Robin.
- Los backends de negocio no consultan las tablas de Vegapunk: validan la sesion
  contra `/api/v1/auth/me` solo en las operaciones de identidad. El proxy de
  desarrollo y el controlador de pasarela evitan cambiar los contratos del frontend.
- La autorizacion por endpoint se implanto en 2026-12-14 para los recursos de
  identidad (filtro de sesion + politica rol/app en el servicio). Los
  backends de negocio siguen validando su propia sesion; el contrato de
  `GET /api/v1/usuarios` no se ha tocado.
