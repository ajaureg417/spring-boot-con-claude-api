# Plan técnico: Spec 13

Cómo se implementa [`spec.md`](spec.md) respetando las constituciones de
[backend](../constitution.md) y [frontend](../../../4-react/specs/constitution.md).
`app/` = `src/main/java/com/andres/course/claude/springboot/springapi/app/`.

## 1. Contrato de la API

### `/api/roles` (solo `ADMIN`)

| Petición | Respuesta |
|---|---|
| `GET /api/roles` | 200, lista completa ordenada por nombre |
| `GET /api/roles/{id}` | 200; 404 |
| `POST /api/roles` | 201 + `Location`; 400; 409 nombre repetido |
| `PUT /api/roles/{id}` | 200; 400; 404; 409 rol del sistema |
| `DELETE /api/roles/{id}` | 204; 404; 409 rol del sistema o en uso |

```json
{
  "id": 3, "name": "SOPORTE", "description": "Consulta clientes",
  "permissions": ["CUSTOMERS_READ"], "system": false, "userCount": 2,
  "createdAt": "2026-12-12T10:00:00", "updatedAt": null
}
```

| Campo | Regla |
|---|---|
| `name` | obligatorio, 2 a 20, `^[A-Z][A-Z0-9_]*$`, único; no cambia al editar |
| `description` | opcional, máx. 150 |
| `permissions` | al menos uno |
| `id`, `system`, `userCount`, fechas | solo lectura |

### Cambios en contratos existentes

- Login, refresh y `/api/auth/me` devuelven lo mismo que hoy más `permissions`. `/api/users` no cambia.
- `role` inexistente: 400, como hoy.

### Acceso

| Ruta | Regla |
|---|---|
| `GET /api/customers/**` | `CUSTOMERS_READ` |
| resto de `/api/customers/**` | `CUSTOMERS_WRITE` |
| `GET /api/invoices/**` | `INVOICES_READ` |
| resto de `/api/invoices/**` | `INVOICES_WRITE` |
| `/api/users/**`, `/api/roles/**` | rol `ADMIN` |

## 2. Decisiones

| Decisión | Motivo |
|---|---|
| `models/Permission` es un enum; `models/Role` pasa a ser una entity | Los permisos corresponden a reglas del código; los roles son datos. |
| `User.role` es un `String` con el nombre del rol, sin relación JPA | Conserva la columna y el contrato. Una relación haría que Hibernate creara la clave foránea antes de existir las filas de `roles`. |
| La clave foránea `users.role` → `roles.name` se crea por SQL, después de insertar los roles | Cubre la carrera entre asignar y eliminar un rol. |
| El nombre no se edita | Está en `users.role` y en los tokens vigentes. |
| `ADMIN` recibe siempre todos los permisos por código | Un permiso futuro no puede dejar al administrador sin acceso. |
| DTO aparte (`SessionUserDto`) para login, refresh y `/me` | Poner `permissions` en `UserDto` obligaría a consultar el rol de cada usuario del listado. Excepción al DTO único, que M-03 anota en la constitución. |
| El JWT lleva los permisos en el claim `permissions` | La autenticación sigue sin consultar la base. |

## 3. Base de datos

Orden del script, idempotente:

1. Crear `roles` y `role_permissions` si no existen (en desarrollo las crea Hibernate).
2. Insertar `USER` y `ADMIN` con sus permisos si faltan.
3. `alter table users drop constraint if exists users_role_check`.
4. Crear la clave foránea `fk_users_role`.

- **Desarrollo:** sentencias en `data.sql`, que corre después de Hibernate y antes de `AdminUserInitializer`. Sin bloques `DO $$`: el separador de sentencias de Spring los corta en cada `;`. La clave se elimina si existe y se vuelve a crear.
- **Producción:** el mismo contenido como `specs/13-roles/migration.sql`. Se aplica **antes** de desplegar y con OK del usuario.

## 4. Frontend (`4-react/src/`)

`schemas/role.ts`, `services/roleService.ts`, `hooks/useRoles.ts`,
`pages/{RolesPage,RoleCreatePage,RoleEditPage}.tsx`, `components/roles/{RoleTable,RoleForm}.tsx`.
`lib/permissions.ts` pasa a leer `user.permissions`; el resto de la interfaz no cambia.

## 5. Riesgos

- **Tokens emitidos antes del cambio** no llevan `permissions`: sus usuarios reciben 403 hasta que el token vence (15 minutos) o vuelven a entrar. Aceptado.
- **`ApplicationTests` usa la base del `.env`**: antes de correrlo se comprueba que apunte a `localhost`.
- **`update` de Hibernate no elimina el `CHECK` antiguo**: lo hace el script. Sin él, asignar un rol nuevo falla con un error de integridad.
- **Alta de un usuario con un rol que se elimina a la vez:** la clave foránea lo rechaza y `GlobalExceptionHandler` responde 409.
