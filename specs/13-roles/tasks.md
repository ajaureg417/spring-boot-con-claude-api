# Tareas: Spec 13 (Fase M)

Se ejecutan **una a una** con la skill `sdd-next-task` (desde la sesión de `4-react`).
Definición de "hecho" en la constitución de cada repo:
[backend](../constitution.md#5-calidad-definición-de-hecho) y
[frontend](../../../4-react/specs/constitution.md#5-calidad-definición-de-hecho).
Rama `feature/roles` en los dos repos.

Rutas: `app/` = `src/main/java/com/andres/course/claude/springboot/springapi/app/`,
`test/` = `src/test/java/com/andres/course/claude/springboot/springapi/app/`. Las tareas con
`Repo: 4-react` usan rutas relativas a `4-react/src/`.

- [x] **M-01** Roles y usuarios sobre la tabla `roles`
  - Depende de: E-06
  - Cubre: RF-13-01, RF-13-02, RF-13-03, RF-13-04, RNF-13-01, RNF-13-03
  - Archivos: `app/models/{Role,Permission,User}.java`, `app/repositories/{RoleRepository,UserRepository,UserSpecifications}.java`, `app/dto/{UserDto,UserFilter}.java`, `app/services/UserServiceImpl.java`, `app/security/JwtService.java`, `app/config/AdminUserInitializer.java`, `src/main/resources/data.sql`, tests que usan el enum
  - Hecho cuando: se cumple CA-13-5; `USER` y `ADMIN` existen como filas del sistema; `users_role_check` desaparece y existe `fk_users_role`; un rol inexistente responde 400 al crear, editar y filtrar; las reglas de uno mismo y del último administrador no cambian; el segundo arranque no genera cambios de esquema fuera del script
  - Verificación: comprobar que `DB_URL` es local; DDL en seco; `./mvnw test`; dos arranques y consulta de `pg_constraint`
  - Nota: el DDL no se revisó en seco. DevTools reinició el backend encendido al compilar y aplicó el esquema a la base local (solo a ella); se revisó después en el log y en `pg_constraint`. La revisión en seco se repite en M-04.
  - Commit: "Guarda los roles en la base de datos"

- [x] **M-02** CRUD de roles
  - Depende de: M-01
  - Cubre: RF-13-05, RF-13-06, RF-13-09, RNF-13-03
  - Archivos: `app/dto/RoleDto.java`, `app/mappers/RoleMapper.java`, `app/services/{RoleService,RoleServiceImpl}.java`, `app/controllers/RoleController.java`, `app/config/SecurityConfig.java`, `app/services/RefreshTokenService*.java`, `test/controllers/RoleControllerTest.java`, `test/services/RoleServiceImplTest.java`
  - Hecho cuando: se cumplen CA-13-1, CA-13-2 y CA-13-3; cambiar permisos revoca los refresh tokens de sus usuarios
  - Verificación: `./mvnw test`
  - Commit: "Agrega el CRUD de roles"

- [x] **M-03** Permisos en el token y en las reglas de acceso
  - Depende de: M-02
  - Cubre: RF-13-07, RF-13-08, RNF-13-03
  - Archivos: `app/security/{JwtService,JwtAuthenticationFilter,AuthTokens}.java`, `app/config/SecurityConfig.java`, `app/dto/SessionUserDto.java`, `app/services/AuthServiceImpl.java`, `app/controllers/AuthController.java`, `specs/constitution.md` (reglas de acceso y excepción del DTO), `test/security/{TestRequests,JwtServiceTest}.java`, tests de controllers
  - Hecho cuando: se cumple CA-13-4; `permissions` sale en login, refresh y `/me`
  - Verificación: `./mvnw test`; curl con un usuario de prueba de solo lectura en la base local
  - Commit: "Controla el acceso con los permisos del rol"

- [x] **M-04** Migración para producción
  - Depende de: M-03
  - Cubre: RNF-13-01, RNF-13-02
  - Archivos: `specs/13-roles/migration.sql`
  - Hecho cuando: aplicada dos veces sobre una base local temporal con el esquema anterior, la aplicación arranca con `ddl-auto=validate`; los usuarios existentes conservan su rol
  - Verificación: base temporal en el contenedor local, que se elimina al terminar; **no** se aplica a Supabase
  - Commit: "Agrega la migración de roles para producción"

- [x] **M-05** Documentar el backend
  - Depende de: M-04
  - Cubre: RNF-13-04
  - Archivos: `README.md`, `CLAUDE.md`
  - Hecho cuando: documentan `/api/roles`, permisos, `permissions` en la sesión, la migración y que `Role` ya no es un enum
  - Verificación: `./mvnw test`; ejemplos curl del README
  - Commit: "Documenta los roles y permisos"

- [x] **M-06** Datos de roles en el frontend
  - Depende de: M-05
  - Repo: `4-react`
  - Cubre: RF-13-10, RF-13-12
  - Archivos: `schemas/{role,auth,user}.ts`, `services/roleService.ts`, `hooks/useRoles.ts`, `lib/{queryKeys,permissions}.ts`
  - Hecho cuando: `can()` usa `user.permissions`; `ADMIN` y `USER` ven lo mismo que antes
  - Verificación: `npm run build && npm run lint`; navegador como `ADMIN` y `USER`
  - Nota: `USERS_MANAGE` pasó a llamarse `ACCESS_MANAGE`, porque también cubre los roles.
  - Commit: "Agrega los datos de roles y los permisos de la sesión"

- [x] **M-07** Pantalla de roles
  - Depende de: M-06
  - Repo: `4-react`
  - Cubre: RF-13-10
  - Archivos: `pages/{RolesPage,RoleCreatePage,RoleEditPage}.tsx`, `components/roles/{RoleTable,RoleForm}.tsx`, `App.tsx`, `components/layout/Navbar.tsx`
  - Hecho cuando: se crean, editan y eliminan roles con modal y flash; los del sistema no tienen acciones; un rol en uso muestra el motivo; marcar escribir marca también leer
  - Verificación: `npm run build && npm run lint`; navegador en la base local; 375 px
  - Commit: "Agrega la administración de roles"

- [x] **M-08** Roles en usuarios
  - Depende de: M-07
  - Repo: `4-react`
  - Cubre: RF-13-11, RF-13-12
  - Archivos: `components/users/{UserForm,UserFilters,UserTable}.tsx`, `hooks/useUserFilters.ts`
  - Hecho cuando: se cumple CA-13-6; un usuario con el rol nuevo solo ve lo permitido
  - Verificación: `npm run build && npm run lint`; recorrido completo: crear rol, asignarlo y entrar con ese usuario
  - Commit: "Usa los roles de la API en la administración de usuarios"

- [x] **M-09** Documentar el frontend y cerrar la fase M
  - Depende de: M-08
  - Cubre: RNF-13-04
  - Repos: `3-spring-api` y `4-react`
  - Archivos: frontend `README.md`, `CLAUDE.md`, `specs/README.md`; backend `specs/13-roles/spec.md` (estado: Hecha)
  - Hecho cuando: el frontend documenta roles y `can()`; ambos índices muestran la fase como hecha
  - Verificación: `./mvnw test`; `npm run build && npm run lint`; enlaces revisados
  - Commit: backend "Cierra la spec de roles"; frontend "Documenta la administración de roles"
  - Al cerrar: preguntar al usuario si hace merge a `main` y push en ambos repos, y recordarle que la migración va antes del despliegue
