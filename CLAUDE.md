# CLAUDE.md

## Available skills

| Skill | Ubicación | Propósito |
|---|---|---|
| `spring-boot-best-practices` | `.claude/skills/spring-boot-best-practices/` (en disco es un junction al original de `../2-spring-di`; en git se versiona como copia) | Crea proyectos Spring Boot desde start.spring.io (Maven, Java 25, Boot 4.1.2+, `application.properties`, Maven Wrapper) con capas controllers / services (interface + impl) / repositories / models, DTOs record y Mapper; agrega JPA + PostgreSQL y vistas Thymeleaf + Tailwind solo bajo demanda. |

## Skill trigger rules

Usa `spring-boot-best-practices` cuando el usuario:

- pida crear una API básica o un proyecto **Spring Boot**;
- pida crear un monolito **Spring Web** / Spring MVC con vistas (Thymeleaf);
- pida crear, agregar o modificar un **entity, DTO, mapper, repository, service o controller** de Spring;
- pida agregar **JPA, Hibernate o PostgreSQL** (u otra dependencia de Initializr) a un proyecto Spring;
- pida **añadir, quitar o renombrar un campo** de un recurso existente (hay que propagarlo por entity → DTO → mapper);
- pida agregar **validaciones** al DTO o **manejo de errores** (`exceptions/`, `GlobalExceptionHandler`).

Ejemplos de peticiones que lo activan: "crea la entity Product con su repositorio", "continúa con el
service", "crea el controlador REST para order", "agrega el campo birthDate a Customer".

Invoca el skill **antes** de escribir código de capas y lee `references/layers.md` del skill para usar sus
plantillas. No hace falta para cambios que no tocan las capas (README, `.env`, `.gitignore`, git).

Reglas clave del skill:

- Capas: el controller solo usa la *interface* del servicio y DTOs; nunca inyecta repositorios ni devuelve entidades.
- Servicios siempre como interface + `Impl`, con `@Transactional(readOnly = true)` en la clase y `@Transactional` en escrituras.
- DTOs como `record`, uno solo para request y response, sin `password` ni fechas de auditoría (`createdAt`/`updatedAt`).
- Mapper `@Component` escrito a mano (`toDto`, `toEntity`, `updateEntity`); inyección siempre por constructor.
- Nombres en camelCase con la segunda palabra en mayúscula (`lastName`, `createdAt`, `updatedAt`).
- Verificar con `.\mvnw.cmd -q -DskipTests compile` después de cada cambio.
- Ejecutar la app localmente con `./mvnw -DskipTests spring-boot:run` (Windows: `.\mvnw.cmd -DskipTests spring-boot:run`).
- Con JPA en el classpath, la app y el test `contextLoads` necesitan PostgreSQL accesible.

## Estructura del proyecto

Proyecto Spring Boot generado con el skill (Spring Boot 4.2.0, Java 25, Maven) **con JPA + PostgreSQL**,
con el CRUD REST de clientes (`Customer`) implementado.

- `groupId`: `com.alexis.course.claude.springboot` · `artifactId`: `3-spring-api`
- Package base: `com.alexis.course.claude.springboot.springapi.app` (clase principal `SpringApiApplication`)
- Dependencias: web, validation, springdoc-openapi, devtools, actuator, data-jpa, postgresql, poi-ooxml, openpdf

```
3-spring-api/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/wrapper/           # Maven Wrapper (usar siempre en lugar de mvn)
├── docker-compose.yml                      # postgres:18-alpine "spring-api-postgres" + dpage/pgadmin4 "spring-api-pgadmin" (:5050), restart: unless-stopped
├── pgadmin/servers.json                    # servidor pre-registrado en pgAdmin (host "postgres")
├── src/main/java/com/alexis/course/claude/springboot/springapi/app/
│   ├── SpringApiApplication.java
│   ├── config/
│   │   └── CustomerSeeder.java             # ApplicationRunner: 20 clientes vía CustomerService si la tabla está vacía (app.seed.enabled / SEED_ENABLED)
│   ├── controllers/
│   │   └── CustomerController.java         # /api/customers: GET, GET /{id}, GET /email/{email}, POST (201), PUT /{id}, DELETE /{id} (204)
│   ├── converters/                         # AbstractSmartHttpMessageConverter de solo escritura: CustomerDto y List<CustomerDto>
│   │   ├── ExportMediaTypes.java           # TEXT_CSV, XLSX
│   │   ├── CustomerExportConverter.java    # base: canWrite por tipo genérico, writeOne/writeList, LABELS/values(), cliente-{id}.{ext} o clientes.{ext}
│   │   ├── CustomerCsvConverter.java       # text/csv, UTF-8 con BOM, attachment
│   │   ├── CustomerExcelConverter.java     # xlsx con Apache POI, attachment (lista: autofiltro y cabecera fija)
│   │   └── CustomerPdfConverter.java       # PDF minimalista con OpenPDF 4 (org.openpdf.text), attachment (con inline Swagger UI lo corrompe); lista A4 horizontal paginada
│   ├── services/
│   │   ├── CustomerService.java            # contrato: findAll, findById, findByEmail, create, update, delete
│   │   └── CustomerServiceImpl.java        # @Transactional; email único -> DuplicateResourceException (409)
│   ├── repositories/
│   │   └── CustomerRepository.java         # JpaRepository<Customer, Long>: findByEmail, existsByEmail
│   ├── models/
│   │   └── Customer.java                   # @Entity "customers": name, lastName, email (único), phone, address, createdAt/updatedAt (LocalDate)
│   ├── dto/
│   │   └── CustomerDto.java                # record request/response, sin createdAt/updatedAt
│   ├── mappers/
│   │   └── CustomerMapper.java             # toDto, toEntity, updateEntity
│   └── exceptions/
│       ├── ResourceNotFoundException.java  # 404
│       ├── DuplicateResourceException.java # 409
│       └── GlobalExceptionHandler.java     # ProblemDetail: 404, 409 (servicio y unique de BD), 400 validación ("errors": campo -> mensaje) y JSON mal formado
├── src/main/resources/
│   └── application.properties              # Swagger UI, Actuator, datasource PostgreSQL y JPA
└── src/test/java/.../springapi/app/
    ├── SpringApiApplicationTests.java      # contextLoads (requiere BD)
    ├── controllers/CustomerControllerTests.java     # MockMvc standalone + servicio mock, sin BD
    ├── controllers/CustomerExportTests.java         # content negotiation JSON/CSV/XLSX/PDF de lista y detalle, sin BD
    └── exceptions/GlobalExceptionHandlerTests.java  # MockMvc standalone, sin BD
```

Notas del proyecto:

- `.env` (raíz, excluido de git) se carga con `spring.config.import=optional:file:.env[.properties]`;
  `.env.example` es la plantilla versionada. Las variables reales del sistema tienen prioridad.
- Datasource por variables de entorno `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`; por defecto
  `jdbc:postgresql://localhost:5432/spring_api` con `postgres`/`postgres`.
- PostgreSQL corre en Docker: `docker compose up -d` (usa `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` del `.env`).
  pgAdmin en http://localhost:5050 con `PGADMIN_EMAIL` / `PGADMIN_PASSWORD` del `.env`.
  Docker Desktop está instalado por usuario: si `docker` no está en el PATH de la sesión, usar
  `C:\Users\Aorus\AppData\Local\Programs\DockerDesktop\resources\bin`.
- Content negotiation: la lista `GET /api/customers` y el detalle `GET /api/customers/{id}` declaran
  `produces` JSON (primero = por defecto), CSV, XLSX y PDF; también aceptan `?format=json|csv|xlsx|pdf`
  (`spring.mvc.contentnegotiation.*`). `/email/{email}` no declara `produces`, así que también exporta.
  Los conversores son `@Component` y Spring Boot los registra solos. Un 404 sigue saliendo como problem+json.
- En tests standalone (`MockMvcBuilders.standaloneSetup`) los conversores se pasan con
  `setMessageConverters(new JacksonJsonHttpMessageConverter(), ...)` (Spring 7 no tiene `setCustomMessageConverters`).
- Dependencias extra en el pom: `poi-ooxml` y `openpdf` (versiones en `<properties>`).
- `application.properties` se lee en ISO-8859-1: escribir tildes y ñ como escapes Unicode.

Compilar: `.\mvnw.cmd -q -DskipTests compile` · Tests: `.\mvnw.cmd test` (requiere PostgreSQL levantado con Docker).
