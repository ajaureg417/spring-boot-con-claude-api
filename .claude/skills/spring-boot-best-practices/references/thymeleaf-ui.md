# Interfaz web: Thymeleaf + layout compartido + Tailwind CSS

Úsalo solo cuando el usuario pida un monolito Spring Web / vistas HTML. Requiere la dependencia
`thymeleaf` (`init_project.py --thymeleaf`, o añade `spring-boot-starter-thymeleaf` al pom de un
proyecto existente).

El layout usa **fragmentos parametrizados de Thymeleaf estándar**: no hace falta el
Layout Dialect ni ninguna dependencia extra. Tailwind se carga con el build de navegador v4
desde CDN, así no hay pipeline de Node; si el usuario quiere build de producción, coméntalo
como mejora (Tailwind CLI generando `static/css/app.css`).

## Estructura

```
src/main/resources/
├── templates/
│   ├── layouts/base.html        # esqueleto: <head>, header, main centrado, footer
│   ├── fragments/header.html    # <header> + <nav>
│   ├── fragments/footer.html    # <footer>
│   └── products/                # una carpeta por recurso
│       ├── list.html
│       └── form.html
└── static/css/                  # CSS propio opcional
```

Controladores de vistas en `controllers/web/` (`@Controller`), separados de los
`@RestController` de `controllers/`. Ambos delegan en la misma interface de servicio y trabajan
con DTOs; nunca con entidades ni repositorios.

## `templates/layouts/base.html`

```html
<!DOCTYPE html>
<html lang="es" xmlns:th="http://www.thymeleaf.org" th:fragment="layout(title, content)">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title th:replace="${title}">App</title>
    <script src="https://cdn.jsdelivr.net/npm/@tailwindcss/browser@4"></script>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 text-slate-800">
    <header th:replace="~{fragments/header :: header}"></header>

    <main class="flex-1 w-full max-w-5xl mx-auto px-4 py-10" th:insert="${content}"></main>

    <footer th:replace="~{fragments/footer :: footer}"></footer>
</body>
</html>
```

## `templates/fragments/header.html`

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<body>
<header th:fragment="header" class="bg-white border-b border-slate-200">
    <nav class="max-w-5xl mx-auto px-4 h-16 flex items-center justify-between">
        <a th:href="@{/}" class="text-lg font-semibold text-indigo-600">App</a>
        <ul class="flex gap-6 text-sm font-medium">
            <li><a th:href="@{/}" class="hover:text-indigo-600">Inicio</a></li>
            <li><a th:href="@{/products}" class="hover:text-indigo-600">Productos</a></li>
        </ul>
    </nav>
</header>
</body>
</html>
```

Cambia "App" por el nombre de la aplicación y añade un `<li>` por recurso nuevo.

## `templates/fragments/footer.html`

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<body>
<footer th:fragment="footer" class="bg-white border-t border-slate-200">
    <div class="max-w-5xl mx-auto px-4 py-6 text-sm text-slate-500 text-center">
        &copy; <span th:text="${#temporals.year(#temporals.createNow())}">2026</span> App
    </div>
</footer>
</body>
</html>
```

## Página que usa el layout — `templates/products/list.html`

La página pasa su `<title>` y su `<section>` al layout; todo lo demás lo pone `base.html`.

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org"
      th:replace="~{layouts/base :: layout(~{::title}, ~{::section})}">
<head>
    <title>Productos</title>
</head>
<body>
<section>
    <div class="flex items-center justify-between mb-6">
        <h1 class="text-2xl font-bold">Productos</h1>
        <a th:href="@{/products/new}"
           class="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-500">Nuevo</a>
    </div>
    <div class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <table class="w-full text-left text-sm">
            <thead class="bg-slate-100 text-slate-600">
            <tr><th class="px-4 py-3">Nombre</th><th class="px-4 py-3">Precio</th><th class="px-4 py-3"></th></tr>
            </thead>
            <tbody>
            <tr th:each="p : ${products}" class="border-t border-slate-100">
                <td class="px-4 py-3" th:text="${p.name}">Nombre</td>
                <td class="px-4 py-3" th:text="${#numbers.formatDecimal(p.price, 1, 2)}">0.00</td>
                <td class="px-4 py-3 text-right">
                    <a th:href="@{/products/{id}/edit(id=${p.id})}" class="text-indigo-600 hover:underline">Editar</a>
                </td>
            </tr>
            <tr th:if="${#lists.isEmpty(products)}">
                <td colspan="3" class="px-4 py-6 text-center text-slate-500">Sin registros</td>
            </tr>
            </tbody>
        </table>
    </div>
</section>
</body>
</html>
```

## Formulario — `templates/products/form.html`

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org"
      th:replace="~{layouts/base :: layout(~{::title}, ~{::section})}">
<head>
    <title>Producto</title>
</head>
<body>
<section class="max-w-xl mx-auto">
    <h1 class="text-2xl font-bold mb-6" th:text="${product.id == null} ? 'Nuevo producto' : 'Editar producto'">Producto</h1>
    <form th:action="${product.id == null} ? @{/products} : @{/products/{id}(id=${product.id})}"
          th:object="${product}" method="post"
          class="space-y-4 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <div>
            <label for="name" class="block text-sm font-medium mb-1">Nombre</label>
            <input id="name" th:field="*{name}" class="w-full rounded-lg border border-slate-300 px-3 py-2">
            <p th:if="${#fields.hasErrors('name')}" th:errors="*{name}" class="mt-1 text-sm text-red-600"></p>
        </div>
        <div>
            <label for="price" class="block text-sm font-medium mb-1">Precio</label>
            <input id="price" type="number" step="0.01" th:field="*{price}" class="w-full rounded-lg border border-slate-300 px-3 py-2">
            <p th:if="${#fields.hasErrors('price')}" th:errors="*{price}" class="mt-1 text-sm text-red-600"></p>
        </div>
        <button type="submit" class="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-500">Guardar</button>
    </form>
</section>
</body>
</html>
```

## Controlador de vistas — `controllers/web/ProductViewController.java`

```java
package {pkg}.controllers.web;

import {pkg}.dto.ProductDto;
import {pkg}.services.ProductService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/products")
public class ProductViewController {

    private final ProductService service;

    public ProductViewController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("products", service.findAll());
        return "products/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("product", new ProductDto(null, null, null, null));
        return "products/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("product") ProductDto product, BindingResult result) {
        if (result.hasErrors()) {
            return "products/form";
        }
        service.create(product);
        return "redirect:/products";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("product", service.findById(id));
        return "products/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("product") ProductDto product,
                         BindingResult result) {
        if (result.hasErrors()) {
            return "products/form";
        }
        service.update(id, product);
        return "redirect:/products";
    }
}
```

Los records funcionan como `@ModelAttribute` (Spring usa binding por constructor) y Thymeleaf
lee sus componentes con `${p.name}` / `*{name}`.

Para la página de inicio basta un `HomeController` en `controllers/web` que devuelva
`"index"`, con `templates/index.html` usando el mismo layout.
