# Vegapunk — Plataforma de identidad

Vegapunk es la plataforma común de **identidad, autorización y servicios transversales**
para las aplicaciones **Franky** (trazabilidad de madera) y **Robin** (presupuestos y
obras). No contiene reglas de negocio ni entidades de ninguno de los dos dominios.

La arquitectura completa está en [`ARCHITECTURE.md`](ARCHITECTURE.md).

## Stack

- Java 21 + Spring Boot 3.3 + Maven
- PostgreSQL + Flyway
- Spring Data JPA

## Estructura

```
src/main/java/com/somacyl/vegapunk/
├── application/
│   ├── auth/          # Login, validación y revocación de tokens
│   └── usuario/       # Casos de uso de usuarios
├── domain/
│   ├── model/usuario/ # Usuario, Rol, App
│   └── port/out/      # UsuarioRepository
└── infrastructure/
    ├── adapters/in/web/       # /api/v1/auth y /api/v1/usuarios
    ├── adapters/out/persistence/
    └── configuration/
```

## Configuración

| Variable | Uso |
| --- | --- |
| `VEGAPUNK_DB_URL` | JDBC de PostgreSQL (por defecto `jdbc:postgresql://localhost:5432/vegapunk`). |
| `VEGAPUNK_DB_USER` | Usuario de BD (por defecto `postgres`; en despliegue separado `vegapunk_app`). |
| `VEGAPUNK_DB_PASSWORD` | Password, nunca en el repositorio. |

Perfil por defecto: PostgreSQL en `public` (compatibilidad con instalaciones existentes).
Perfil `postgres`: schema `vegapunk`, Flyway con historial propio.

## Puesta en marcha

```bash
mvn spring-boot:run
```

Con schema separado:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Tests:

```bash
mvn test
```

## API

| Método | Ruta | Uso |
| --- | --- | --- |
| `POST` | `/api/v1/auth/login` | `{username,password,app}` → token persistido en BD. |
| `GET` | `/api/v1/auth/me` | Valida `Authorization: Bearer <token>`. |
| `POST` | `/api/v1/auth/logout` | Revoca el token. |
| `GET/POST/PUT/DELETE` | `/api/v1/usuarios` | Gestión de usuarios. |

`app` es `FRANKY` o `ROBIN`; un usuario pertenece a una única aplicación.

## Separación de datos

- Scripts en [`deploy/sql`](deploy/sql): creación de schemas, roles y permisos.
- `docker-compose.yml` de referencia en [`deploy`](deploy) para levantar las tres
  aplicaciones con PostgreSQL/PostGIS.
- La migración física de tablas existentes es manual y está documentada en
  `deploy/sql/02_move_tables_to_schemas.sql.example`.

## Documentación relacionada

- [`ARCHITECTURE.md`](ARCHITECTURE.md) — contexto, contenedores, contratos y límites.
- Repositorios de producto: `robin` (Robin) y `lagalley` (Franky).
