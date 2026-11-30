# Taskora — Planificador de Tareas Full-Stack

Aplicación web para planificación y gestión de tareas con subtareas, colaboradores y fases, construida con **Spring Boot**, **MySQL**, **Spring Security + JWT** y un frontend en **HTML, CSS y JavaScript Vanilla** conectado vía `fetch`.

## Tecnologías

- **Backend:** Java 21, Spring Boot 4.2, Spring Web MVC, Spring Data JPA, Jakarta Validation, Spring Security, JJWT (`HttpOnly` cookie + Bearer), MySQL Connector/J.
- **Base de datos:** MySQL 8+ (`taskora_db`).
- **Frontend:** HTML5, CSS3, JavaScript Vanilla (`fetch`, `async/await`).
- **Pruebas:** JUnit 5, Spring Boot MockMvc (unitarias, `@WebMvcTest` y E2E contra MySQL) y `node:test` para el frontend.

## Estructura del proyecto

```text
Taskora/
├── backend/
│   └── taskora/         # Proyecto Spring Boot (Gradle)
└── frontend/            # Interfaz web en JavaScript Vanilla
```

## Requisitos previos

- **Java 21**
- **MySQL 8+** ejecutándose en `localhost:3306`
- **Navegador web** y un servidor estático local (por ejemplo, Live Server de VS Code o Python)
- **Node.js 20+** (opcional, para ejecutar los tests unitarios del frontend)

## Configuración y ejecución

### 1. Backend (Spring Boot + MySQL)

1. Copia la plantilla de variables de entorno:
   - Origen: `backend/taskora/.env.example`
   - Destino: `backend/taskora/.env`
2. Completa en `backend/taskora/.env` tus credenciales de MySQL (`spring.datasource.username`, `spring.datasource.password`) y una clave `jwt.secret`.
3. Arranca el servidor desde `backend/taskora`:

   ```powershell
   # Windows (PowerShell)
   .\gradlew.bat bootRun
   ```

   ```bash
   # Linux / macOS
   ./gradlew bootRun
   ```

El backend iniciará en `http://localhost:8080`. La base de datos `taskora_db` y sus tablas (`usuarios`, `tareas`, `tarea_usuarios`, `fases`, `fase_usuarios`) se crean o actualizan automáticamente (`createDatabaseIfNotExist=true` y `ddl-auto=update`).

### 2. Frontend (JavaScript Vanilla)

Sirve la carpeta `frontend/` con un servidor local (por ejemplo Live Server en VS Code o `python -m http.server 5500` desde `frontend/`) y abre la URL en el navegador.

> La configuración CORS del backend acepta orígenes `http://localhost:*` y `http://127.0.0.1:*` con credenciales (`credentials: 'include'`) para la cookie `HttpOnly`.

### Usuarios de prueba (precargados automáticamente)

Al iniciar el backend por primera vez se crean dos cuentas con tareas, subtareas, colaboradores y fases de ejemplo:

| Usuario | Correo | Contraseña | Rol en demo |
| :--- | :--- | :--- | :--- |
| Julian Lozano | `julian@taskora.com` | `Taskora123*` | Propietario principal y colaborador |
| Laura Gomez | `laura@taskora.com` | `Taskora123*` | Colaboradora y propietaria de tarea compartida |

## Endpoints principales de la API

### Autenticación y usuarios
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Registra un usuario (contraseña BCrypt) y emite cookie JWT |
| `POST` | `/api/auth/login` | Inicia sesión y emite cookie `HttpOnly` (`taskora_token`) |
| `POST` | `/api/auth/logout` | Cierra sesión limpiando la cookie |
| `GET` | `/api/auth/me` | Devuelve el usuario autenticado actual |
| `GET` | `/api/users/search?q=...` | Busca usuarios activos por nombre o correo |

### Tareas, subtareas, colaboradores y fases (requieren sesión)
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/tasks?estado=...&search=...` | Lista tareas accesibles con filtros opcionales |
| `GET` | `/api/tasks/{id}` | Obtiene el detalle de una tarea |
| `POST` | `/api/tasks` | Crea una tarea (o subtarea si incluye `tareaPadreId`) |
| `PUT` | `/api/tasks/{id}` | Edita una tarea existente |
| `PATCH` | `/api/tasks/{id}/status` | Actualiza el estado (`POR HACER`, `EN PROCESO`, `REVISIÓN`, `HECHO`) |
| `DELETE` | `/api/tasks/{id}` | Elimina una tarea (solo propietario) |
| `GET` | `/api/tasks/{id}/subtasks` | Lista las subtareas de una tarea |
| `GET` / `POST` / `DELETE` | `/api/tasks/{id}/collaborators` | Gestiona colaboradores (máx. 10 usuarios por tarea) |
| `GET` / `POST` / `PUT` / `DELETE` | `/api/tasks/{id}/phases` | Gestiona fases de una tarea (máx. 25 fases) |
| `POST` / `PATCH` / `DELETE` | `/api/tasks/{id}/phases/{phaseId}/assignees` | Asigna colaboradores a una fase y marca su avance |

## Pruebas automatizadas

### Backend (unitarias, WebMvc y E2E contra MySQL)
```powershell
cd backend/taskora
.\gradlew.bat test
```

### Frontend (`node:test`)
```powershell
node --test frontend/tests/services/api.test.js frontend/tests/components/auth.test.js frontend/tests/components/task-form.test.js frontend/tests/TaskManager.test.js
```
