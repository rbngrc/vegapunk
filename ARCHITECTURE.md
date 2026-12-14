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
  application/auth/          # Login, validacion y revocacion de tokens
  application/usuario/       # Casos de uso de usuarios
  domain/model/usuario/      # Usuario, Rol, App
  domain/port/out/           # UsuarioRepository
  infrastructure/
    adapters/in/web/auth/    # /api/v1/auth
    adapters/in/web/         # /api/v1/usuarios
    adapters/out/persistence/# JPA de usuarios y tokens
    configuration/           # CORS y configuracion web
```

## API de identidad

| Metodo | Ruta | Descripcion |
| --- | --- | --- |
| `POST` | `/api/v1/auth/login` | `{username,password,app}` -> token persistido en BD. |
| `GET` | `/api/v1/auth/me` | Valida `Authorization: Bearer <token>`. |
| `POST` | `/api/v1/auth/logout` | Revoca el token. |
| `GET/POST/PUT/DELETE` | `/api/v1/usuarios` | Gestion de usuarios (sin cambios de contrato). |

`app` es `FRANKY` o `ROBIN`. Un usuario pertenece a una unica aplicacion; no hay
crossover de credenciales. Los roles de Robin son `ROBIN_EMPRESA`,
`ROBIN_CONTRATANTE`, `ROBIN_DIRECCION_OBRA` y `ROBIN_MASTER`.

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

Estado auditado (2026-12-02). Detalle y decisiones pendientes en `SECURITY.md`.

- **Critico**: `/api/v1/usuarios` no exige autenticacion. Cualquier cliente puede
  listar, crear, actualizar o borrar usuarios, incluidos roles master. No se ha
  impuesto una politica de roles porque no esta definida; propuesta en `SECURITY.md`.
- Las cuentas semilla de `V202610060001` y `V202611160010` comparten un hash
  SHA-256 debil y una contrasena por defecto. Rotar/desactivar antes de exponer.
- Contrasenas con SHA-256 sin sal, sin limite de intentos y tokens opacos
  almacenados en claro (12 h). Plan de migracion en `SECURITY.md`.
- Las respuestas de login/me/logout llevan `Cache-Control: no-store`; un token
  solo es valido para la `app` del usuario que lo genero.

## Limites deliberados

- Vegapunk **no** expone endpoints de negocio ni repositorios de Franky/Robin.
- Los backends de negocio no consultan las tablas de Vegapunk: validan la sesion
  contra `/api/v1/auth/me` solo en las operaciones de identidad. El proxy de
  desarrollo y el controlador de pasarela evitan cambiar los contratos del frontend.
- La autorizacion por endpoint (enforcement) sigue pendiente; hoy se conserva el
  comportamiento historico para no romper funcionalidad. El plan de implantacion
  (filtro, validacion de `app`, endpoints publicos y migracion del frontend) esta
  en `SECURITY.md`.
