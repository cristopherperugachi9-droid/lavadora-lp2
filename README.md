# Lavadora de Autos · Sistema de turnos de lavado

Examen supletorio de Lenguajes de Programación II (ITQ) · Tema 4.

Módulo web para administrar los turnos de lavado de una lavadora de autos: registra vehículos, les asigna una
bahía y controla que **una bahía no tenga dos turnos en proceso al mismo tiempo**. Está construido sobre el
proyecto base de cine ([docs/README-cine.md](docs/README-cine.md)), del que reutiliza el login con JWT, el
`ApiError`, el manejador de errores y la configuración de SOAP.

| Pieza | Tecnología | Puerto |
|---|---|---|
| Backend REST y SOAP | Spring Boot 4.1, Java 25, JDBC, Spring-WS | 8095 |
| Frontend | Angular 19, formularios reactivos | 4260 |
| Base de datos `lavadora` | PostgreSQL 15 o superior (probado en 18) | 5432 |

```
Angular ──REST + JWT──► TurnoController ─┐
                                         ├─► TurnoService ─► TurnoRepository ─► PostgreSQL
SoapUI ───SOAP + JWT──► TurnoEndpoint ───┘   (reglas)        (SQL)
```

Documentos: [explicación del código](docs/EXPLICACION.md) · [pruebas ejecutadas](docs/PRUEBAS.md) · [declaración de IA](IA.md)

## 1. Requisitos

JDK 25 o superior, Maven 3.9, Node.js 18 o superior y PostgreSQL 15 o superior.

## 2. Base de datos

Desde PowerShell, en la carpeta del proyecto. Pide la clave de `postgres`, crea la base `lavadora` y carga los dos scripts:

```powershell
.\crear-bd.ps1
```

- **`bd.sql`**: las 2 tablas del módulo (`bahia` y `turno`) con sus restricciones y 5 registros en cada una.
  Funciona solo, sobre una base vacía, y se puede repetir.
- **`bd-base.sql`**: las tablas del proyecto base. Hace falta por la tabla `usuario`, que usa el login.
  Al repetirlo borra las cuentas creadas; para reiniciar solo los turnos basta con `bd.sql`:

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -d lavadora -f bd.sql
```

## 3. Backend

Copia `.env.example` como `.env` y completa `DB_CLAVE`, `JWT_CLAVE` (32 caracteres o más) y `ADMIN_CLAVE` (8 o
más). El archivo `.env` está en `.gitignore`: no se sube a Git.

```powershell
mvn spring-boot:run
```

## 4. Frontend

```powershell
cd frontend
```

```powershell
npm install
```

```powershell
npm start
```

Abre <http://localhost:4260>. Después del ingreso se muestra `/turnos`. La sesión se cierra tras 20 segundos sin
actividad: es una función del proyecto base (`frontend/src/app/core/inactividad.service.ts`).

## 5. Usuarios de prueba por rol

| Rol | Usuario | Clave | Puede |
|---|---|---|---|
| `ADMIN` | el de `ADMIN_USUARIO` (`admin`) | la de `ADMIN_CLAVE` en tu `.env` | todo, incluido eliminar |
| `TAQUILLERO` (se muestra como «Operador») | `operador` | `Operador2026` | listar, registrar y editar |

El administrador se crea al arrancar el backend. El operador se crea con la petición *Crear operador* de la
colección de Insomnia, o en la pantalla **Crear cuenta** (cédula de prueba válida: `1719998880`).

## 6. API REST

Todas las rutas exigen `Authorization: Bearer <token>`. El token lo entrega `POST /api/v1/auth/login`.

| Método y ruta | Respuestas |
|---|---|
| `GET /api/v1/turnos` | 200 |
| `GET /api/v1/turnos/{id}` | 200 · 404 |
| `POST /api/v1/turnos` | 201 + `Location` · 400 · 409 |
| `PUT /api/v1/turnos/{id}` | 200 · 400 · 404 · 409 |
| `DELETE /api/v1/turnos/{id}` | 204 · 403 si no es administrador · 404 |
| `GET /api/v1/bahias` | 200 |

Sin token, todas responden 401. Los errores usan el `ApiError` del proyecto base, con un mensaje por campo:

```json
{ "estado": 409, "error": "Conflict",
  "mensaje": "No se puede asignar este turno porque la bahía seleccionada ya tiene un vehículo en proceso de lavado.",
  "ruta": "/api/v1/turnos", "errores": { "bahiaId": "No se puede asignar…" } }
```

## 7. Servicio SOAP

- WSDL (público): <http://localhost:8095/ws/turnos?wsdl>
- Endpoint: `POST http://localhost:8095/ws/turnos`, `Content-Type: text/xml`, con el mismo token JWT que REST.
- Operación: `consultarTurnoPorCodigo(codigo)`.

Si el código no existe responde un SOAP Fault (con HTTP 500, como manda SOAP 1.1). Sin token responde 401.

## 8. Cómo probar

Pruebas unitarias:

```powershell
mvn test
```

**Insomnia.** Importa [docs/insomnia-lavadora.json](docs/insomnia-lavadora.json), pon tu `ADMIN_CLAVE` en el
entorno *Local* y ejecuta las peticiones en orden. El nombre de cada una indica el código HTTP esperado.

**SoapUI.** *File › New SOAP Project* con la URL del WSDL. En la petición, agrega en la pestaña *Headers* la
cabecera `Authorization` con valor `Bearer <token>`. Hay mensajes listos en `docs/soap/`:
`08-consultarTurno-existente.xml`, `09-consultarTurno-inexistente.xml` y `10-consultarTurno-codigo-vacio.xml`.

**Recorrido para la defensa**

1. Entra como operador, registra un turno en la bahía 4 y edítalo. No aparece el botón Eliminar.
2. Registra otro turno *En proceso* en la bahía 4: **409**.
3. En Insomnia: todos los campos mal (**400**), sin token (**401**) y eliminar como operador (**403**).
4. Consulta por SOAP el código que registraste y luego `LVD-9999` (**SOAP Fault**).
5. Entra como administrador y elimina el turno.

## 9. Estructura del módulo

```
bd.sql                                      tablas bahia y turno
src/main/java/edu/uio/cine/lavadora/
├── controller/   TurnoController, BahiaController
├── dto/          TurnoRequest (entrada), TurnoResponse y BahiaResponse (salida)
├── service/      TurnoService y BahiaService (interfaces) con su Impl
├── repository/   TurnoRepository y BahiaRepository (interfaces) con su Jdbc…
├── model/        Turno, Bahia, EstadoTurno
└── soap/         TurnoEndpoint, TurnoSoapConfig
src/main/resources/wsdl/turnos.xsd          contrato SOAP
src/test/java/edu/uio/cine/lavadora/        pruebas del Service y del DTO
frontend/src/app/lavadora/                  marco, listado, formulario, servicio HTTP y tema visual
docs/                                       colección, mensajes SOAP y documentos
```

**Cambios en el proyecto base:** `JwtFiltro` (protege `/ws/turnos` y corrige un acceso sin token con la URL
codificada), `RestriccionesBd` (mensajes de las restricciones nuevas), puertos y base de datos propios,
rechazo de decimales en campos enteros, y el aspecto de las pantallas de ingreso y registro. Los módulos del cine siguen funcionando.

## 10. Git

```powershell
git log --oneline
```

El commit `base-supletorio` marca el punto de partida. Cuando termines tus cambios y completes `IA.md`:

```powershell
git add -A
```

```powershell
git commit -m "Completa la declaración de IA"
```

```powershell
git tag examen-supletorio
```

```powershell
git push origin main --tags
```
