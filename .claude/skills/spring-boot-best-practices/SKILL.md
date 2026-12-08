---
name: spring-boot-best-practices
description: Genera y mantiene proyectos Spring Boot (Maven, Java 25, Spring Boot 4.1.2+) creados con start.spring.io, con arquitectura por capas controllers / services (interface + impl) / repositories / models, DTOs como records, clase Mapper explícita y, bajo demanda, persistencia JPA/Hibernate con PostgreSQL y vistas Thymeleaf + Tailwind. Usa este skill siempre que el usuario pida crear una API básica o un proyecto Spring Boot, un monolito Spring Web/MVC, o crear, agregar o modificar un entity, DTO, mapper, repository, service o controller de Spring, o agregar JPA, Hibernate o PostgreSQL a un proyecto Spring, aunque no mencione el skill ni las capas explícitamente.
---

# Spring Boot best practices

Dos modos de uso:

- **A. Crear proyecto** — el workspace no tiene `pom.xml`, o el usuario pide "crea una API / proyecto Spring Boot".
- **B. Agregar o modificar un recurso** — ya existe el proyecto y el usuario pide un entity, repository,
  service, controller, CRUD, vistas, o agregar base de datos.

Las plantillas de código están en `references/`; léelas antes de escribir código de capas:

| Archivo | Cuándo leerlo |
|---|---|
| `references/layers.md` | Siempre que generes entity/model, DTO, mapper, repository, service, controller, excepciones o `application.properties` |
| `references/thymeleaf-ui.md` | Solo si el usuario pide interfaz web / monolito Spring Web / vistas HTML |

## A. Crear el proyecto

Usa siempre la herramienta oficial Spring Initializr (https://start.spring.io) a través del script
incluido, que aplica todas las convenciones de forma determinista:

```bash
python .claude/skills/spring-boot-best-practices/scripts/init_project.py --dir <workspace> [--thymeleaf] [--jpa]
```

Qué fija el script (y por qué no conviene improvisarlo a mano):

- **Build**: Maven, packaging `jar`, Java `25`, `application.properties` (no YAML).
- **Spring Boot**: consulta los metadatos de Initializr y elige la última versión **estable**
  (sin SNAPSHOT/M/RC) `>= 4.1.2`. No pongas una versión de memoria: Initializr solo genera versiones
  soportadas, y la que recuerdes puede haber dejado de estarlo. `--boot-version` solo si el usuario lo pide.
- **Coordenadas**: `groupId = com.alexis.course.claude.springboot`; `artifactId` = nombre del
  directorio del workspace.
- **Package base**: `com.alexis.course.claude.springboot.{artifactId}.app`. Como un package Java no admite
  guiones ni empezar con dígito, el artifactId se sanea: minúsculas, sin separadores y sin dígitos
  iniciales (`2-spring-di` → `...springboot.springdi.app`; clase `SpringDiApplication`). Dilo al usuario
  cuando el nombre cambie.
- **Dependencias base**: `web`, `validation`, `springdoc-openapi` (Swagger UI), `devtools`, `actuator`.
  - `--thymeleaf`: solo si se pide interfaz web / monolito Spring Web.
  - `--jpa`: agrega `data-jpa` + `postgresql`. **Solo** si el usuario pidió explícitamente base de datos,
    JPA, Hibernate, PostgreSQL o entidades persistentes. Por defecto el proyecto se crea sin persistencia,
    porque con JPA en el classpath la app no arranca sin una BD configurada.
- **Maven Wrapper**: `.mvn/wrapper/`, `mvnw` (ejecutable) y `mvnw.cmd`.
- **Packages de capas**: `models`, `dto`, `mappers`, `repositories`, `services`, `controllers`, `exceptions`.
- No sobrescribe archivos existentes (usa `--force` solo con permiso del usuario).

Después del script:

1. Añade al `application.properties` el bloque base (Swagger UI + Actuator) de `references/layers.md` §8,
   y el bloque de datasource/JPA solo si se usó `--jpa`.
2. Si el usuario describió recursos (p. ej. "API de productos"), genéralos con el flujo B.
3. Verifica que compila: `./mvnw -q -DskipTests compile` (en PowerShell: `.\mvnw.cmd -q -DskipTests compile`).
4. Informa: versión de Spring Boot elegida, package base, dependencias, y cómo ejecutar.

## B. Agregar o modificar un recurso

### Dependencias bajo demanda

Si la petición implica persistencia (crear un *entity*, un `JpaRepository`, "guardar en base de datos",
JPA, Hibernate, PostgreSQL) y el `pom.xml` aún no tiene `spring-boot-starter-data-jpa`, agrégalas desde
Initializr con la misma versión de Boot del proyecto:

```bash
python .claude/skills/spring-boot-best-practices/scripts/add_dependencies.py --dir <proyecto> --deps data-jpa,postgresql
```

Luego añade el bloque datasource/JPA de `references/layers.md` §8. El mismo script sirve para otras
dependencias de Initializr que el usuario pida (p. ej. `--deps thymeleaf`). Si un recurso ya existía con
el repositorio en memoria (§4b), conviértelo a entity JPA + `JpaRepository`; el servicio no debería cambiar.

Si el recurso no implica persistencia y el proyecto no tiene JPA, usa el modelo POJO + repositorio en
memoria de §4b, y menciona al usuario que puede pedir persistencia PostgreSQL más adelante.

### Archivos por recurso (ejemplo `Product`)

```
{pkg}/
├── models/Product.java                 # @Entity (o POJO sin JPA)
├── dto/ProductDto.java                 # record: request y response
├── mappers/ProductMapper.java          # @Component: entity <-> dto
├── repositories/ProductRepository.java # interface extends JpaRepository<Product, Long>
├── services/ProductService.java        # contrato (interface)
├── services/ProductServiceImpl.java    # @Service, lógica de negocio
├── controllers/ProductController.java  # @RestController /api/products
└── exceptions/                         # ResourceNotFoundException + GlobalExceptionHandler (una vez por proyecto)
```

### Responsabilidades por capa

La separación existe para que cada capa se pueda cambiar y probar sin tocar las demás: la API HTTP no
conoce la BD, y la BD no se filtra al contrato JSON.

- **controllers** — solo endpoints REST: recibe DTOs con `@Valid`, delega en la *interface* del servicio y
  devuelve DTOs (`ResponseEntity` cuando el status importa: 201 + `Location` al crear, 204 al borrar). Nunca
  inyecta repositorios ni toca entidades, y no contiene lógica de negocio.
- **services** — siempre interface + `Impl`. Contiene la lógica de negocio, orquesta repositorios, maneja
  transacciones cuando hay JPA (`@Transactional(readOnly = true)` a nivel de clase, `@Transactional` en
  escrituras; sin JPA `spring-tx` no está en el classpath, así que se omite) y
  convierte entidad ↔ DTO usando el Mapper. Su contrato expone solo DTOs.
- **repositories** — interfaces que extienden `JpaRepository<Entity, Long>`; solo métodos derivados que se usen.
- **models** — entidades JPA (clases, no records). Auditoría `createdAt`/`updatedAt` con `@PrePersist`/`@PreUpdate`.
- **dto** — `record` con validaciones de Bean Validation. **Un mismo record para request y response**
  (`id` nulo al crear). Excluye campos sensibles o de auditoría: `password`, `created_at`, `updated_at`,
  `create_at`, `update_at` y similares (tokens, secretos).
- **Recursos con password** — el password se exige al crear mediante un **record de registro**
  (`{Entity}RegistrationDto`): solo entrada, con los campos del DTO más `password`, usado únicamente en
  `POST`. El DTO principal sigue sin password y es el que se devuelve y se usa en `PUT`, así el password
  nunca sale en una respuesta ni se pisa en un update. La columna `password` es `nullable = false`. Ver
  `references/layers.md` §2b.
- **mappers** — clase `@Component` escrita a mano, con `toDto(entity)`, `toEntity(dto)` y
  `updateEntity(dto, entity)`. Conversión explícita (sin MapStruct salvo que el usuario lo pida) para que
  quede claro qué campos cruzan la frontera; `updateEntity` evita pisar campos sensibles en updates.
- Inyección siempre por constructor; nada de `@Autowired` en campos.

Al **modificar** un recurso existente (p. ej. añadir un campo), propaga el cambio por todas las capas
afectadas: entity → DTO (si no es sensible) → mapper (`toDto`, `updateEntity`) → vistas/formularios si hay.

## Interfaz web (monolito Spring Web)

Cuando el usuario pida vistas HTML: Thymeleaf con layout reutilizable y Tailwind CSS, siguiendo
`references/thymeleaf-ui.md`: `templates/layouts/base.html`, `templates/fragments/header.html` (header +
navbar), `templates/fragments/footer.html`, HTML semántico (`header`, `main` centrado, `footer`) y una
carpeta de vistas por recurso. Los `@Controller` de vistas van en `controllers/web/` y usan la misma
interface de servicio y los mismos DTOs que la API REST.

## Ejecutar la aplicación

Comando predeterminado para arrancar localmente, siempre con el Maven Wrapper:

```bash
./mvnw -DskipTests spring-boot:run
```

En Windows PowerShell: `.\mvnw.cmd -DskipTests spring-boot:run`. Si el proyecto tiene JPA, recuerda que
necesita PostgreSQL accesible (variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`). URLs útiles:
`/swagger-ui.html`, `/v3/api-docs`, `/actuator/health`.

## Checklist final

- [ ] Compila con `./mvnw -q -DskipTests compile`.
- [ ] Ningún controller inyecta un repository ni devuelve una entidad.
- [ ] Cada service tiene interface + Impl y su contrato solo usa DTOs.
- [ ] Los DTOs son records sin password ni timestamps de auditoría (el único con password es el
      `*RegistrationDto` de entrada del `POST`).
- [ ] JPA/PostgreSQL solo están en el pom si el usuario pidió persistencia.
- [ ] `CLAUDE.md` del proyecto lista este skill en "Available skills" y "Skill trigger rules"
      (créalo o complétalo si falta).
