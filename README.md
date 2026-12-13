# Silos Monitoreo - Backend

Tres microservicios Spring Boot 3.5 (Java 17) con MySQL 8.4. Los consume la app Android `silos-monitoreo-android`.

| Servicio | Puerto | Base de datos | Build | Responsabilidad |
|---|---|---|---|---|
| ms-auth | 8081 | silos_auth_db | Maven | Registro, login (JWT), perfil, recuperacion de contrasena y gestion de usuarios |
| ms-silos | 8082 | silos_core_db | Gradle | Granjas, silos y ajuste de nivel |
| ms-movimientos | 8083 | silos_mov_db | Gradle | Historial de entradas y salidas |

Los tres comparten el secreto JWT (`JWT_SECRET`, minimo 32 caracteres). Swagger en `http://localhost:<puerto>/swagger-ui.html`.

## Arranque rapido (IntelliJ)

1. Base de datos: `docker compose up -d` (solo MySQL; crea las 3 bases).
2. `ms-auth`: `.\mvnw spring-boot:run` dentro de `ms-auth`.
3. `ms-silos`: `.\gradlew.bat bootRun` dentro de `ms-silos`.
4. `ms-movimientos`: `.\gradlew.bat bootRun` dentro de `ms-movimientos`.

Los datos de ejemplo se cargan solos (DataSeeder): 4 usuarios, 3 granjas y 7 silos.

## Arranque todo en Docker

`docker compose --profile full up -d --build`

No mezcles este modo con los servicios corriendo en IntelliJ: usan los mismos puertos.

## Usuarios de prueba

| Correo | Clave | Rol |
|---|---|---|
| operador@silos.com | operador123 | OPERADOR |
| admin@silos.com | admin123 | ADMINISTRADOR |
| jefe@silos.com | jefe123 | JEFATURA |
| supervisor@silos.com | supervisor123 | SUPERVISOR (solo lectura) |

## Endpoints

**ms-auth**: `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/recuperar`, `POST /api/auth/restablecer` (publicos), `GET /api/auth/me`, `PUT /api/auth/me` (editar perfil), `PUT /api/auth/me/contrasena` (cambiar contrasena), `GET /api/usuarios`, `PUT /api/usuarios/{id}/rol`, `DELETE /api/usuarios/{id}`, `PUT /api/usuarios/{id}/activar` (solo ADMINISTRADOR).

**ms-silos**: `GET /api/granjas`, `GET /api/granjas/{id}`, `GET /api/silos?estado=`, `GET /api/silos/{id}`, `POST|PUT|DELETE /api/silos` (ADMINISTRADOR), `POST /api/silos/{id}/movimientos` (ADMINISTRADOR u OPERADOR).

**ms-movimientos**: `GET /api/movimientos?siloId=&tipo=`, `GET /api/movimientos/{id}`, `POST` y `PUT /api/movimientos/{id}` (ADMINISTRADOR u OPERADOR), `DELETE /api/movimientos/{id}` (ADMINISTRADOR).

Errores en JSON con timestamp, status, error, message y path (400, 401, 403, 404, 409).

## Roles

| Rol | Permisos |
|---|---|
| ADMINISTRADOR | Todo: CRUD de silos, movimientos, usuarios y roles |
| OPERADOR | Consulta y registra movimientos |
| JEFATURA | Solo consulta (dashboard y reportes) |
| SUPERVISOR | Solo consulta de silos, alertas e historial; no registra ni modifica |

## Recuperacion de contrasena (modo academico)

1. `POST /api/auth/recuperar` con `{"email": "..."}` genera un codigo de 6 digitos valido por 15 minutos. Al no haber servidor de correo, el codigo viaja en el campo `codigo` de la respuesta (`app.recuperacion.exponer-codigo=true`). En produccion se pone en `false` y se envia por correo.
2. `POST /api/auth/restablecer` con `{"email": "...", "codigo": "123456", "nuevaContrasena": "..."}` cambia la clave y borra el codigo.
3. La respuesta es la misma exista o no el correo, para no revelar que cuentas estan registradas. El codigo se guarda con hash BCrypt.

## Base de datos existente

Al iniciar, ms-auth convierte la columna `usuarios.rol` a VARCHAR(20) (RolColumnMigration) para aceptar el rol SUPERVISOR sin borrar datos. Las columnas nuevas de recuperacion las crea Hibernate solo.

## Pruebas

- ms-auth: `.\mvnw test`
- ms-silos y ms-movimientos: `.\gradlew.bat test`

Los tests `contextLoads` necesitan MySQL arriba. Los demas usan Mockito.

## Variables de entorno

`DB_PASSWORD` (por defecto root1234) y `JWT_SECRET`. Los valores por defecto son solo para desarrollo y evaluacion.
