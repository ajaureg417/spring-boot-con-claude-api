# Spec 13: Roles administrables

| | |
|---|---|
| Fase | M (M-01 a M-05 backend; M-06 a M-08 frontend; M-09 ambos) |
| Repos | `3-spring-api` y `4-react` |
| Estado | Pendiente |
| Depende de | Spec 01 (hecha) y specs 02 a 05 de `4-react` |
| La necesitan | — |
| Constituciones | [backend](../constitution.md) y [frontend](../../../4-react/specs/constitution.md) |

## Resumen

El administrador crea roles nuevos, decide qué permite cada uno sobre clientes y
facturas, y los asigna a usuarios.

## Contexto

Hoy `Role` es un enum (`USER`, `ADMIN`) y `SecurityConfig` decide el acceso por nombre de
rol. La spec 01 dejó la creación de roles fuera de alcance; esta spec la incorpora.

Un rol sin permisos no serviría: recibiría 403 en todo. Por eso cada rol lleva permisos de
una lista fija. Administrar usuarios y roles sigue reservado a `ADMIN` y **no es un
permiso asignable**: así nadie puede ampliarse el acceso y la regla del último
administrador (spec 01) sigue siendo válida sin cambios.

La tabla `users` tiene un `CHECK` generado por Hibernate, `users_role_check`, que solo
admite `USER` y `ADMIN` (comprobado en la base local). Hay que quitarlo.

## Historias de usuario

- **HU-13-1** Como `ADMIN` quiero crear un rol con los permisos que elijo.
- **HU-13-2** Como `ADMIN` quiero asignar ese rol a un usuario.
- **HU-13-3** Como usuario con un rol nuevo quiero ver solo lo que puedo hacer.
- **HU-13-4** Como responsable quiero que los roles del sistema no se puedan alterar.

## Criterios de aceptación

**CA-13-1 Administrar roles**
- Cuando un `ADMIN` crea `SOPORTE` con `CUSTOMERS_READ`, entonces recibe 201 y aparece en `GET /api/roles`.
- Cuando el nombre ya existe, entonces recibe 409.
- Cuando el nombre no cumple el formato o no hay permisos, entonces recibe 400 con el error en su campo.
- Cuando alguien sin `ADMIN` llama a `/api/roles`, entonces recibe 403.

**CA-13-2 Roles del sistema**
- Cuando intento editar o eliminar `USER` o `ADMIN`, entonces recibo 409 y nada cambia.

**CA-13-3 Roles en uso**
- Cuando elimino un rol con usuarios asignados, entonces recibo 409 e indica cuántos son.

**CA-13-4 Permisos efectivos**
- Dado un usuario con `CUSTOMERS_READ`, entonces `GET /api/customers` responde 200, y `POST /api/customers` y `GET /api/invoices` responden 403.
- Dado un rol con `CUSTOMERS_WRITE`, entonces también puede leer clientes.
- Dado cualquier rol distinto de `ADMIN`, entonces `/api/users` y `/api/roles` responden 403.
- Cuando cambian los permisos de un rol, entonces sus usuarios reciben los nuevos al volver a entrar, como máximo 15 minutos después.

**CA-13-5 Compatibilidad**
- Los usuarios actuales conservan su rol y su acceso.
- `UserDto.role` sigue siendo un texto (`"USER"`), y un rol inexistente responde 400, al crear, al editar y al filtrar.
- Las reglas de uno mismo y del último administrador responden igual que antes.

**CA-13-6 Pantallas**
- Cuando creo un rol, entonces aparece en el formulario y en el filtro de usuarios sin recargar.
- Los roles del sistema se ven señalados y sin acciones.
- Eliminar usa el modal de confirmación, y todo cambio muestra su mensaje flash.
- Un usuario con rol de solo lectura no ve botones de escritura.

## Requisitos funcionales

| ID | Requisito |
|---|---|
| RF-13-01 | Los roles se guardan en la base con nombre, descripción, permisos y marca de sistema. |
| RF-13-02 | Permisos fijos: `CUSTOMERS_READ`, `CUSTOMERS_WRITE`, `INVOICES_READ`, `INVOICES_WRITE`. Escribir incluye leer. |
| RF-13-03 | `USER` (leer clientes y facturas) y `ADMIN` (todo) existen siempre y no se modifican ni eliminan. |
| RF-13-04 | El rol de un usuario se valida contra la tabla y conserva el contrato actual. |
| RF-13-05 | CRUD `/api/roles`, solo `ADMIN`. |
| RF-13-06 | Un rol con usuarios asignados no se elimina (409). |
| RF-13-07 | El acceso a clientes y facturas depende de los permisos del rol. |
| RF-13-08 | Login, refresh y `/api/auth/me` incluyen `permissions`. |
| RF-13-09 | Cambiar los permisos de un rol revoca los refresh tokens de sus usuarios. |
| RF-13-10 | Pantalla para listar, crear, editar y eliminar roles, con modal y flash. |
| RF-13-11 | El formulario y el filtro de usuarios toman los roles de la API. |
| RF-13-12 | La interfaz muestra las acciones según `permissions`. |

## Requisitos no funcionales

| ID | Requisito |
|---|---|
| RNF-13-01 | Ningún cambio de esquema se aplica a Supabase sin revisar el DDL en seco y sin el OK explícito del usuario. |
| RNF-13-02 | Migración escrita e idempotente para `prod` (`ddl-auto=validate`). |
| RNF-13-03 | Los tests existentes siguen pasando, ajustados solo donde `Role` deja de ser un enum, y hay tests nuevos de roles y permisos. |
| RNF-13-04 | Constitución, `README.md` y `CLAUDE.md` de ambos repos reflejan el nuevo modelo. |

## Fuera de alcance

- Más de un rol por usuario.
- Crear permisos nuevos desde la pantalla: cada permiso corresponde a una regla del código.
- Permisos para administrar usuarios o roles.
- Renombrar un rol.
