# Plantillas por capa (ejemplo: `Product`)

Ejemplo completo de un recurso. Sustituye `{pkg}` por el package base
(`com.alexis.course.claude.springboot.{artifact}.app`) y `Product` por la entidad pedida.
Las plantillas compilan tal cual con Spring Boot 4.x, Hibernate 7 y Java 25.

Las secciones 1 y 4 (entity JPA y `JpaRepository`) y el bloque de datasource de la sección 8
**requieren** `spring-boot-starter-data-jpa` + `postgresql` en el pom. Si aún no están, agrégalas
primero con `scripts/add_dependencies.py --deps data-jpa,postgresql`. Si el proyecto no tiene
persistencia, usa la variante en memoria de la sección 4b.

Contenido:
1. Entity (`models`)
2. DTO record (`dto`) — y 2b. record de registro para recursos con password
3. Mapper (`mappers`)
4. Repository (`repositories`) — JPA, y 4b. variante en memoria sin JPA
5. Service: interface + impl (`services`)
6. REST controller (`controllers`)
7. Excepciones y handler global (`exceptions`)
8. `application.properties`

---

## 1. Entity — `models/Product.java`

Clase JPA (las entidades no pueden ser records). Los campos de auditoría se rellenan con
callbacks JPA estándar, así no dependemos de anotaciones específicas de Hibernate.

```java
package {pkg}.models;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Product() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
```

Si la entidad tiene `password` u otro dato sensible: guárdalo en la entidad (hasheado) y **nunca** lo
pongas en el DTO principal. Se recibe solo al crear, con el record de registro de §2b.

## 2. DTO — `dto/ProductDto.java`

Un único record sirve como request y response. `id` es `null` al crear y lo rellena el servidor
en la respuesta. Sin `password`, `createdAt`, `updatedAt` ni equivalentes.

```java
package {pkg}.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductDto(
        Long id,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 500) String description,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) @Digits(integer = 10, fraction = 2) BigDecimal price
) {
}
```

## 2b. Recursos con password: record de registro

Cuando la entidad tiene `password`, se pide al crear con un record **solo de entrada** que repite
los campos editables del DTO principal y añade `password`. El DTO principal (`CustomerDto(id, name,
email)`) no cambia: es la respuesta de todos los endpoints y la entrada de `PUT`.

```java
package {pkg}.dto;

import jakarta.validation.constraints.*;

public record CustomerRegistrationDto(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(min = 8, max = 72) String password
) {
}
```

Cómo encaja en las demás capas (ejemplo `Customer`):

- **Entity**: `@Column(nullable = false) private String password;` guarda el hash, nunca el texto plano.
- **Mapper**: además de `toDto`/`toEntity`/`updateEntity`, un
  `Customer toEntity(CustomerRegistrationDto dto, String passwordHash)`. `updateEntity(CustomerDto, Customer)`
  no toca el password.
- **Service**: `CustomerDto create(CustomerRegistrationDto dto)` hashea el password, mapea y guarda;
  `update(Long id, CustomerDto dto)` no recibe password.
- **Controller**: `@PostMapping` recibe `@Valid @RequestBody CustomerRegistrationDto` y devuelve
  `CustomerDto` (201 + `Location`); `@PutMapping` recibe `CustomerDto`.
- **Hash**: usa `PasswordEncoder` de `org.springframework.security:spring-security-crypto` (sin
  `<version>`, la gestiona el parent de Spring Boot) con un bean `BCryptPasswordEncoder` en
  `config/PasswordConfig`. No está en start.spring.io como dependencia suelta y el starter completo de
  Spring Security protegería todos los endpoints, así que agrégala a mano al pom e infórmalo al usuario.

## 3. Mapper — `mappers/ProductMapper.java`

Conversión explícita, sin librerías de mapeo. `updateEntity` copia solo los campos del DTO, de
modo que los campos sensibles y de auditoría de la entidad nunca se pisan en un update.

```java
package {pkg}.mappers;

import {pkg}.dto.ProductDto;
import {pkg}.models.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public ProductDto toDto(Product entity) {
        if (entity == null) {
            return null;
        }
        return new ProductDto(entity.getId(), entity.getName(), entity.getDescription(), entity.getPrice());
    }

    public Product toEntity(ProductDto dto) {
        if (dto == null) {
            return null;
        }
        Product entity = new Product();
        updateEntity(dto, entity);
        return entity;
    }

    public void updateEntity(ProductDto dto, Product entity) {
        entity.setName(dto.name());
        entity.setDescription(dto.description());
        entity.setPrice(dto.price());
    }
}
```

## 4. Repository — `repositories/ProductRepository.java`

```java
package {pkg}.repositories;

import {pkg}.models.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByNameIgnoreCase(String name);
}
```

Añade solo los métodos derivados que el servicio realmente use.

## 4b. Variante sin JPA (proyecto sin persistencia todavía)

Cuando el usuario pide un recurso pero no pidió base de datos, el modelo es un POJO sin
anotaciones `jakarta.persistence` y el repositorio es un `@Repository` en memoria con la misma
forma que el de JPA (`findAll`, `findById`, `save`, `delete`), así el servicio no cambia el día que
se migre a `JpaRepository`. Mantén el `id`, `createdAt` y `updatedAt` en el modelo y asígnalos en
`save`.

```text
@Repository
public class ProductRepository {
    private final Map<Long, Product> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public List<Product> findAll() { return List.copyOf(store.values()); }
    public Optional<Product> findById(Long id) { return Optional.ofNullable(store.get(id)); }
    public Product save(Product p) {
        if (p.getId() == null) { p.setId(sequence.incrementAndGet()); }
        store.put(p.getId(), p);
        return p;
    }
    public void delete(Product p) { store.remove(p.getId()); }
}
```

## 5. Service — `services/ProductService.java` + `services/ProductServiceImpl.java`

El contrato expone solo DTOs; las entidades no salen de la capa de servicio.

`@Transactional` (de `spring-tx`) solo está en el classpath cuando el proyecto tiene
`spring-boot-starter-data-jpa`. Sin JPA (repositorio en memoria, §4b), quita el import y las
anotaciones `@Transactional`; al agregar JPA, vuelve a ponerlas tal como aparecen abajo.

```java
package {pkg}.services;

import {pkg}.dto.ProductDto;
import java.util.List;

public interface ProductService {

    List<ProductDto> findAll();

    ProductDto findById(Long id);

    ProductDto create(ProductDto dto);

    ProductDto update(Long id, ProductDto dto);

    void delete(Long id);
}
```

```java
package {pkg}.services;

import {pkg}.dto.ProductDto;
import {pkg}.exceptions.ResourceNotFoundException;
import {pkg}.mappers.ProductMapper;
import {pkg}.models.Product;
import {pkg}.repositories.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository repository;
    private final ProductMapper mapper;

    public ProductServiceImpl(ProductRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<ProductDto> findAll() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    @Override
    public ProductDto findById(Long id) {
        return mapper.toDto(getOrThrow(id));
    }

    @Override
    @Transactional
    public ProductDto create(ProductDto dto) {
        Product entity = mapper.toEntity(dto);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public ProductDto update(Long id, ProductDto dto) {
        Product entity = getOrThrow(id);
        mapper.updateEntity(dto, entity);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private Product getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + id + " not found"));
    }
}
```

## 6. REST controller — `controllers/ProductController.java`

Solo HTTP: valida (`@Valid`), delega en el servicio (inyectando la **interface**) y devuelve DTOs.
Nada de repositorios ni entidades aquí.

```java
package {pkg}.controllers;

import {pkg}.dto.ProductDto;
import {pkg}.services.ProductService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProductDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ProductDto findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<ProductDto> create(@Valid @RequestBody ProductDto dto) {
        ProductDto created = service.create(dto);
        return ResponseEntity.created(URI.create("/api/products/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ProductDto update(@PathVariable Long id, @Valid @RequestBody ProductDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
```

## 7. Excepciones — `exceptions/`

Se crean una sola vez por proyecto; reutilízalas para cada recurso nuevo.

```java
package {pkg}.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
```

```java
package {pkg}.exceptions;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(annotations = RestController.class)
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        problem.setProperty("errors", errors);
        return problem;
    }
}
```

`annotations = RestController.class` limita este advice a los `@RestController`. No uses
`basePackages = "{pkg}.controllers"`: también cubriría `controllers.web` (los subpackages entran) y
las vistas Thymeleaf recibirían errores en JSON. En las vistas, `@ResponseStatus(NOT_FOUND)` de
`ResourceNotFoundException` hace que Spring responda 404 con su página de error.

## 8. `application.properties`

Base, al crear el proyecto (debajo de `spring.application.name`):

```properties
# --- OpenAPI / Swagger UI ---
springdoc.api-docs.path=/v3/api-docs
springdoc.swagger-ui.path=/swagger-ui.html

# --- Actuator ---
management.endpoints.web.exposure.include=health,info
management.endpoint.health.show-details=when-authorized
```

Solo cuando se agrega JPA/PostgreSQL. Credenciales vía variables de entorno con valores por defecto
para desarrollo local; nunca credenciales reales en el repo. El nombre de BD por defecto es el
artifactId en snake_case sin dígitos iniciales (`2-spring-di` → `spring_di`).

```properties
# --- Datasource (PostgreSQL) ---
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/spring_di}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:postgres}

# --- JPA / Hibernate ---
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.format_sql=true
```

Con JPA en el classpath, el test `contextLoads` generado por Initializr necesita una BD
PostgreSQL accesible; avisa al usuario y arranca con `-DskipTests` si no la hay.
