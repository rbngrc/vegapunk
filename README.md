# Vegapunk — Backend de Franky

Backend de **Franky**, aplicación de gestión forestal orientada al cumplimiento **EUDR** (PEFC y SURE). Construido con **Spring Boot 3.3 + Java 17 + Maven** y arquitectura **hexagonal**.

El frontend (React/TypeScript) vive en un repositorio separado: **`lagalley`**.

## Stack

- **Java 17 + Spring Boot 3.3.0**
- **Maven**
- **PostgreSQL + Hibernate Spatial (PostGIS)** — geometrías (SRID 4326)
- **Flyway** — migraciones versionadas
- **Arquitectura hexagonal**: `domain/ → application/ → infrastructure/`

## Estructura

```
src/main/java/com/somacyl/vegapunk/
├── domain/
│   ├── model/        # Entidades puras + value objects (Parcela, Camion, Transporte, …)
│   └── port/out/     # Interfaces de repositorio y clientes (WfsClient, WmsClient)
├── application/
│   └── <dominio>/    # Application services + DTOs Request/Response + mappers
└── infrastructure/
    ├── adapters/in/web/      # REST controllers + manejo de excepciones
    ├── adapters/out/persistence/  # DBOs, JPA repos, Mappers, Adapters
    └── configuration/        # WebConfig (CORS), BeanConfiguration, SpatialConfiguration
```

## Requisitos

- JDK 17
- Maven 3.8+
- PostgreSQL local con la base `vegapunk`

## Configuración

Archivo `src/main/resources/application.properties`:

| Propiedad | Valor |
|-----------|-------|
| `server.port` | `8080` |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/vegapunk` |
| `spring.datasource.username` | `postgres` |
| `spring.datasource.password` | `root` |
| `spring.jpa.hibernate.ddl-auto` | `validate` |
| `spring.flyway.enabled` | `true` |
| `app.sigpac.cache-path` | `C:/sigpac_cache/` |

## Puesta en marcha

```bash
mvn spring-boot:run
```

Al arrancar se aplican las migraciones Flyway (el esquema de BD se gestiona por versiones, no lo modifica Hibernate).

## Migraciones

Las migraciones Flyway viven en `src/main/resources/db/migration/`. Cubren parcelas, camiones, camioneros, transportes, centros, lotes, personal, maquinaria, proveedores, y las columnas de certificaciones (EUDR/PEFC/SURE) y ubicación (municipio/provincia) de las parcelas.

## API

Base URL: `/api/v1`

- `/parcelas` — CRUD + `search/intersects` + `import` (SIGPAC)
- `/camiones` — CRUD (PK: matrícula)
- `/camioneros` — CRUD (PK: DNI)
- `/transportes` — CRUD + `recalcular-eudr/{parcelaId}`
- `/centros` — CRUD
- `/proveedores` — CRUD
- `/lotes` — CRUD, filtrable por `parcelaId`
- `/maquinaria` — crear/listar por parcela/eliminar
- `/personal` — crear/listar por parcela/eliminar
- `/sigpac` — geometría por RC, recintos, provincias, municipios, proxy WMS, caché GeoJSON
- `/ubicaciones` — provincias y municipios

## Documentación relacionada

La documentación conceptual (PRD, diseño, etc.) está en el repositorio frontend **`lagalley`** (`CONTEXT.md`, `prd.md`, `design.md`, `cambios.md`).
