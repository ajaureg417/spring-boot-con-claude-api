# 3-spring-api

API REST de clientes con Spring Boot, Spring Data JPA y PostgreSQL.

- **Spring Boot** 4.2.0 · **Java** 25 · **Maven** (con Maven Wrapper)
- **Package base:** `com.alexis.course.claude.springboot.springapi.app`
- **Dependencias:** web, validation, springdoc-openapi (Swagger UI), devtools, actuator, data-jpa, postgresql,
  Apache POI (Excel) y OpenPDF (PDF)

## Estructura del repositorio

```
3-spring-api/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/wrapper/              # Maven Wrapper
├── .env.example                               # plantilla de variables de entorno (.env no se versiona)
├── docker-compose.yml                         # PostgreSQL 18 + pgAdmin 4, con restart: unless-stopped
├── pgadmin/servers.json                       # servidor PostgreSQL pre-registrado en pgAdmin
├── CLAUDE.md                                  # instrucciones para Claude Code
├── README.md
├── .claude/skills/spring-boot-best-practices/ # skill de Claude Code usado para generar el proyecto
├── src/main/java/com/alexis/course/claude/springboot/springapi/app/
│   ├── SpringApiApplication.java              # clase principal
│   ├── config/
│   │   └── CustomerSeeder.java                # seed de 20 clientes si la tabla está vacía
│   ├── controllers/
│   │   └── CustomerController.java            # endpoints REST /api/customers
│   ├── converters/
│   │   ├── ExportMediaTypes.java              # media types CSV y XLSX
│   │   ├── CustomerExportConverter.java       # base: detalle o lista, campos y Content-Disposition
│   │   ├── CustomerCsvConverter.java          # text/csv
│   │   ├── CustomerExcelConverter.java        # .xlsx (Apache POI)
│   │   └── CustomerPdfConverter.java          # application/pdf (OpenPDF)
│   ├── services/
│   │   ├── CustomerService.java               # contrato del servicio
│   │   └── CustomerServiceImpl.java           # lógica de negocio y transacciones
│   ├── repositories/
│   │   └── CustomerRepository.java            # JpaRepository: findByEmail, existsByEmail
│   ├── models/
│   │   └── Customer.java                      # entity JPA (tabla customers)
│   ├── dto/
│   │   └── CustomerDto.java                   # record de entrada/salida con validaciones
│   ├── mappers/
│   │   └── CustomerMapper.java                # conversión entity <-> DTO
│   └── exceptions/
│       ├── ResourceNotFoundException.java     # 404
│       ├── DuplicateResourceException.java    # 409
│       └── GlobalExceptionHandler.java        # @RestControllerAdvice: errores en JSON
├── src/main/resources/
│   └── application.properties                 # Swagger, Actuator, datasource y JPA
└── src/test/java/com/alexis/course/claude/springboot/springapi/app/
    ├── SpringApiApplicationTests.java         # contextLoads (requiere PostgreSQL)
    ├── controllers/CustomerControllerTests.java
    ├── controllers/CustomerExportTests.java   # JSON, CSV, Excel y PDF (lista y detalle)
    └── exceptions/GlobalExceptionHandlerTests.java
```

## Modelo `Customer`

| Campo | Columna | Reglas |
|---|---|---|
| `id` | `id` | clave primaria autoincremental |
| `name` | `name` | obligatorio, máx. 80 |
| `lastName` | `last_name` | obligatorio, máx. 80 |
| `email` | `email` | obligatorio, único, formato email, máx. 160 |
| `phone` | `phone` | opcional, máx. 20, solo números, espacios, `+`, `-` y paréntesis |
| `address` | `address` | opcional, máx. 200 |
| `createdAt` | `created_at` | `LocalDate`, se asigna al crear (no se expone en la API) |
| `updatedAt` | `updated_at` | `LocalDate`, se actualiza al editar (no se expone en la API) |

## Endpoints

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/api/customers` | 200 lista en JSON, CSV, Excel o PDF (ver abajo) |
| `GET` | `/api/customers/{id}` | 200 en JSON, CSV, Excel o PDF (ver abajo) · 404 si no existe |
| `GET` | `/api/customers/email/{email}` | 200 en JSON, CSV, Excel o PDF · 404 si no existe |
| `POST` | `/api/customers` | 201 + `Location` · 400 validación · 409 email en uso |
| `PUT` | `/api/customers/{id}` | 200 · 400 · 404 · 409 |
| `DELETE` | `/api/customers/{id}` | 204 · 404 |

Ejemplo de cuerpo para `POST` / `PUT`:

```json
{
  "name": "Ana",
  "lastName": "Pérez",
  "email": "ana@mail.com",
  "phone": "+56 9 1234 5678",
  "address": "Calle 1"
}
```

### Formatos de exportación (content negotiation)

La lista (`GET /api/customers`) y el detalle (`GET /api/customers/{id}` y `/email/{email}`) responden en
el formato que pida el cliente, con la cabecera `Accept` o con el parámetro `?format=`. Sin indicar
nada responden JSON.

| Formato | `Accept` | `?format=` | Lista | Detalle |
|---|---|---|---|---|
| JSON (por defecto) | `application/json` | `json` | arreglo JSON | objeto JSON |
| CSV | `text/csv` | `csv` | descarga `clientes.csv`, una fila por cliente | descarga `cliente-{id}.csv` |
| Excel | `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` | `xlsx` | descarga `clientes.xlsx` con autofiltro y cabecera fija | descarga `cliente-{id}.xlsx` (Campo / Valor) |
| PDF | `application/pdf` | `pdf` | `clientes.pdf` A4 horizontal, paginado | ficha A4 `cliente-{id}.pdf` |

- El CSV va en UTF-8 con BOM y separador coma.
- Todos los formatos se envían como descarga (`Content-Disposition: attachment`) con su nombre de archivo.
  Así Swagger UI los trata como archivo binario y muestra **Download file**; con `inline` Swagger leía el
  PDF como texto y el archivo descargado (`response_....txt`) quedaba dañado.
- El PDF de la lista repite la cabecera de la tabla en cada página y numera las páginas.

```powershell
Invoke-WebRequest http://localhost:8080/api/customers -Headers @{ Accept = 'application/pdf' } -OutFile clientes.pdf
```

O desde el navegador (se descarga el archivo): http://localhost:8080/api/customers?format=pdf ·
http://localhost:8080/api/customers/1?format=pdf

Si el cliente no existe se responde 404 en JSON (`application/problem+json`) aunque se haya pedido otro
formato; un formato no soportado (p. ej. `application/xml`) responde 406. Los conversores están en
`converters/` (Apache POI para Excel, OpenPDF para PDF).

### Errores

Los errores se devuelven como `application/problem+json`. En los errores de validación, `errors`
indica cada campo que falló con su mensaje:

```json
{
  "title": "Error de validación",
  "status": 400,
  "detail": "Hay campos con errores de validación",
  "errors": {
    "name": "El nombre es obligatorio",
    "email": "El email no tiene un formato válido"
  }
}
```

## Base de datos con Docker

`docker-compose.yml` levanta PostgreSQL 18 (contenedor `spring-api-postgres`, puerto 5432) con las
credenciales del `.env` y los datos en el volumen `postgres-data`.

```powershell
docker compose up -d
```

- **`restart: unless-stopped`**: el contenedor vuelve a arrancar solo cuando arranca Docker (por ejemplo
  al reiniciar el equipo), salvo que lo hayas detenido a mano con `docker compose stop`. Para eso
  Docker Desktop debe iniciarse con Windows (*Settings → General → Start Docker Desktop when you sign in*).
- Detener sin borrar datos: `docker compose stop` · Volver a levantar: `docker compose start`
- Borrar contenedor **y datos**: `docker compose down -v`
- Consola SQL: `docker exec -it spring-api-postgres psql -U postgres -d spring_api`

### pgAdmin

El mismo `docker compose up -d` levanta **pgAdmin 4** (contenedor `spring-api-pgadmin`, también con
`restart: unless-stopped`) en http://localhost:5050.

- Login: `PGADMIN_EMAIL` / `PGADMIN_PASSWORD` del `.env` (por defecto `admin@example.com` / `postgres`).
- El servidor **spring-api-postgres** ya aparece registrado (desde `pgadmin/servers.json`); al abrirlo
  pide la contraseña de PostgreSQL (`DB_PASSWORD`). Dentro de pgAdmin el host es `postgres`, no `localhost`.
- La tabla está en *spring-api-postgres → Databases → spring_api → Schemas → public → Tables → customers*.

### Seed de clientes

Al arrancar la API, `config/CustomerSeeder` crea **20 clientes de ejemplo** si la tabla `customers`
está vacía (si ya tiene datos no hace nada). Se crean a través del servicio, así que respetan las
mismas reglas que la API. Se desactiva con `SEED_ENABLED=false` en el `.env`.

## Configuración

La conexión a PostgreSQL se toma de variables de entorno, que pueden definirse en un archivo `.env`
en la raíz del proyecto (se carga con `spring.config.import` y está excluido de git):

```powershell
Copy-Item .env.example .env
```

| Variable | Valor por defecto |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/spring_api` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `DB_NAME` | `spring_api` (solo lo usa `docker-compose.yml`) |
| `SEED_ENABLED` | `true` |
| `PGADMIN_EMAIL` | `admin@example.com` (solo `docker-compose.yml`) |
| `PGADMIN_PASSWORD` | `postgres` (solo `docker-compose.yml`) |

Hibernate crea o actualiza las tablas al arrancar (`spring.jpa.hibernate.ddl-auto=update`).

## Ejecutar

Requiere Java 25 y PostgreSQL accesible (con Docker: `docker compose up -d`).

```powershell
.\mvnw.cmd -DskipTests spring-boot:run
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI: http://localhost:8080/v3/api-docs
- Health: http://localhost:8080/actuator/health

## Tests

Tests del controller y del manejo de errores (no necesitan base de datos):

```powershell
.\mvnw.cmd test "-Dtest=CustomerControllerTests,CustomerExportTests,GlobalExceptionHandlerTests"
```

Todos los tests (`SpringApiApplicationTests` requiere PostgreSQL):

```powershell
.\mvnw.cmd test
```
