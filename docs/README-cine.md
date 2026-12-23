# Cine · gestión de cartelera y reservas

> Documentación del **proyecto base** (cine). El módulo del examen está en el [README principal](../README.md).

Proyecto personal de Lenguaje de Programación 2. Un cine administra su **cartelera de películas**
(con sus directores), **inscribe clientes** y registra **reservas** con cancelación y recargo. Una institución
externa, la **Distribuidora Nacional de Cine**, consulta y registra películas mediante un **servicio SOAP**.

| Pieza | Tecnología | Puerto | Carpeta |
|---|---|---|---|
| Backend (REST + SOAP) | Spring Boot 4, Java 25, JDBC | 8095 | `src/` |
| Front principal | Angular 19 (formularios reactivos) | 4260 | `frontend/` |
| Simulador del sistema externo | HTML + JS + Node (sin dependencias) | 4300 | `simulador-distribuidora/` |
| Base de datos | PostgreSQL 15+ | 5432 | `bd-base.sql` |

```
Angular (4260) ──REST /api/v1 + JWT──┐
                                     ├──► Controller / Endpoint ──► Service ──► Repository (JDBC) ──► PostgreSQL
Simulador (4300) ──SOAP /ws/cine┘        (mismo Service y mismas reglas para los dos)
```

---

## 1. Requisitos

- JDK 25 o superior (el proyecto compila para Java 25).
- Node.js 18 o superior y npm.
- PostgreSQL 15 o superior.
- Opcional: Insomnia o SoapUI para probar a mano.

## 2. Base de datos

```powershell
psql -U postgres -c "CREATE DATABASE lavadora"
```

```powershell
psql -U postgres -d lavadora -f bd-base.sql
```

`bd-base.sql` se puede correr las veces que haga falta: borra las tablas y las vuelve a crear con datos de
ejemplo (7 directores, 8 películas, 5 clientes, 6 reservas, 6 detalles y 5 usuarios). El modelo
entidad–relación está en [`docs/modelo-er.svg`](modelo-er.svg).

| Tabla | Para qué |
|---|---|
| `director` | Directores (tabla relacionada de la cartelera). |
| `pelicula` | Entidad principal. FK a `director`, código único, columna `origen` (`CINE` o `DISTRIBUIDORA`). |
| `cliente` | Personas inscritas. Cédula y correo únicos. |
| `reserva` / `reserva_detalle` | Cabecera y detalle de cada reserva (hasta 5 películas). |
| `usuario` | Personal que entra al sistema (el administrador se crea al arrancar). |

> Si al ingresar aparece «La base de datos no tiene las tablas del sistema», falta ejecutar `bd-base.sql` en la base que usa el backend. Después reinicia el backend para que se cree el administrador.

## 3. Backend

Los secretos **no están en el código**: se leen de variables de entorno. Copia `.env.example` a `.env`
(está en `.gitignore`) y completa los valores, o defínelos en IntelliJ
(*Run › Edit Configurations › Environment variables*).

| Variable | Obligatoria | Ejemplo |
|---|---|---|
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/lavadora` |
| `DB_USUARIO` | no | `postgres` |
| `DB_CLAVE` | **sí** | la clave de tu PostgreSQL |
| `JWT_CLAVE` | **sí** | 32 caracteres o más, al azar |
| `JWT_MINUTOS` | no | `120` |
| `ADMIN_USUARIO` | no | `admin` |
| `ADMIN_CLAVE` | **sí** (primera vez) | 8 caracteres o más |
| `ADMIN_CEDULA` | no | `1722334453` (debe ser una cédula ecuatoriana válida) |

Al arrancar, si no existe, se crea el usuario `ADMIN_USUARIO` con la contraseña `ADMIN_CLAVE`
(guardada con BCrypt, nunca en texto plano) y la cédula `ADMIN_CEDULA`. Si la cédula no es válida, el
administrador no se crea y el registro lo indica.

```powershell
.\mvnw.cmd spring-boot:run
```

Pruebas unitarias (validadores, reglas del Service con repositorios en memoria, Bean Validation y recargos):

```powershell
.\mvnw.cmd test
```

### API REST (`/api/v1`, con JWT)

Primero `POST /api/v1/auth/login` con `{"username","password"}`. La respuesta trae `token`, que se envía
en las demás peticiones como `Authorization: Bearer <token>`.

| Método y ruta | Respuesta |
|---|---|
| `GET /api/v1/peliculas?q=&genero=&pagina=0&tamano=10` | 200, lista; total en la cabecera `X-Total-Count` |
| `GET /api/v1/peliculas/{id}` | 200 o 404 |
| `POST /api/v1/peliculas` | 201 + `Location`; 400 datos inválidos; 409 código repetido |
| `PUT /api/v1/peliculas/{id}` | 200; 400; 404; 409 |
| `DELETE /api/v1/peliculas/{id}` | 204; 404; 409 si tiene reservas |
| `GET/POST /api/v1/directores` | lista con total de películas / 201; 409 si el nombre ya existe |
| `GET/POST /api/v1/clientes`, `GET /api/v1/clientes/{id}` | 201; 400 cédula inválida; 409 cédula o correo repetidos |
| `GET /api/v1/reservas?estado=ACTIVA`, `GET /api/v1/reservas/{id}` | 200 / 404 |
| `POST /api/v1/reservas` | 201; 400; **409 y rollback** si una película no tiene boletos |
| `POST /api/v1/reservas/{id}/cancelacion` | 200 (repone boletos, calcula el recargo); 409 si ya se canceló |
| `POST /api/v1/auth/logout` | 204; el token queda revocado y desde ahí recibe 401 |

### Seguridad de contraseñas y sesión

- **BCrypt (costo 12)** en `seguridad/PasswordHasher` (dependencia `spring-security-crypto`, sin activar Spring
  Security): registro, alta de usuarios y administrador inicial guardan `$2a$12$<salt 22><hash 31>` (60 caracteres).
  El **salt** lo genera BCrypt, es aleatorio y distinto para cada contraseña y viaja dentro del hash, así que el
  login lo verifica con `BCrypt.matches` sin columnas extra. BCrypt solo usa 72 bytes, por eso la contraseña admite
  de 8 a 72 caracteres (Angular, `@Size` y `PasswordHasher`).
- **Base de datos sin cambios de esquema**: `usuario.password_hash VARCHAR(200)` ya admite el hash BCrypt. Las
  cuentas antiguas en PBKDF2 (`pbkdf2_sha256$…`) siguen entrando y, en su primer login correcto, el hash se
  reemplaza por uno BCrypt (`UsuarioRepository.actualizarHash`).
- **Cierre por inactividad**: el front (`core/inactividad.service.ts`) cierra la sesión tras **20 segundos** sin
  movimiento del mouse, clics, teclas, rueda, scroll o toques; cada interacción reinicia el contador. Al cerrar
  llama a `POST /auth/logout` (el backend revoca el token en `JwtService`), borra la sesión de `sessionStorage`,
  reemplaza la página actual por `/login?motivo=inactividad` (con el aviso) y el `authGuard` bloquea las rutas
  protegidas.
| `POST /api/v1/auth/registro` (público) | 201: crea una cuenta **TAQUILLERO** (ignora cualquier rol); 400 cédula inválida o clave débil; 409 cédula o usuario repetidos |
| `POST /api/v1/carga/{directores,peliculas,clientes,reservas,usuarios}` | Un endpoint por tabla. 200 con el resultado de cada fila (línea, correcto, id o motivo) y `tiempoServidorMs`; 400 si el lote está vacío o pasa de 500 filas; 403 en `usuarios` si no eres ADMIN |
| `GET /api/v1/usuarios` | 200 (solo ADMIN); **403** para un taquillero |
| `POST /api/v1/usuarios` | 201 + `Location`; 400 cédula inválida, contraseña débil o rol desconocido; 409 cédula o usuario repetidos; 403 |
| `PATCH /api/v1/usuarios/{id}/activo` | 200; 409 si el admin se desactiva a sí mismo o la cuenta no tiene clave; 403 |

Todos los errores tienen la misma forma (`ApiError`), con un mensaje por campo en `errores`:

```json
{ "estado": 400, "error": "Bad Request", "mensaje": "Revisa los datos marcados.",
  "ruta": "/api/v1/peliculas", "errores": { "codigo": "El código no es válido (dígito de control incorrecto)." } }
```

**Operación transaccional.** Registrar una reserva inserta la cabecera, los detalles y descuenta los
boletos de cada película en una sola transacción JDBC (`setAutoCommit(false)` → `commit()`/`rollback()`)
en `JdbcReservaRepository`. El descuento es `UPDATE … WHERE boletos_disponibles >= ?`: si una película no
alcanza, se hace `rollback()` y no queda guardado nada de la reserva. La cancelación también es transaccional.

**Recargo por cancelación.** Cancelar con 2 días o más de anticipación no cuesta nada; el día anterior a la
función cuesta $1,00 y el mismo día $2,50 (`ReservaServiceImpl.calcularRecargo`, probado en `RecargoTest`).
El código de cada película tiene 13 dígitos con dígito de control (formato EAN-13), validado en Angular,
Spring (`@Codigo13`) y PostgreSQL (`CHECK`). Géneros: acción, comedia, drama, terror, romance, ciencia ficción,
animación y documental.

### Servicio SOAP

- WSDL: <http://localhost:8095/ws/cine?wsdl> (también `/ws/cine.wsdl`).
- Endpoint: `POST http://localhost:8095/ws/cine` con `Content-Type: text/xml`.
- Contrato: `src/main/resources/wsdl/distribuidora.xsd` (el WSDL se genera de él).

| Operación | Qué hace |
|---|---|
| `consultarPelicula(codigo)` | Devuelve los datos reales de la película y si hay boletos disponibles. |
| `registrarPelicula(pelicula)` | Crea la película con `origen = DISTRIBUIDORA`; aparece al instante en el front principal. |
| `cargarPeliculas(pelicula*)` | Carga masiva (hasta 500 por solicitud) con resultado por fila y tiempo del servidor. |

El endpoint convierte el XML al mismo `PeliculaRequest` que usa REST, lo valida con el **mismo Bean
Validation** y llama al **mismo `PeliculaService`**. Si algo no cumple, responde un **SOAP Fault**
(`faultcode` Client) con `<erroresValidacion>` en el `<detail>`, un error por campo. Un código repetido
(UNIQUE de la base) también se rechaza con Fault.

## 4. Front principal (Angular)

```powershell
cd frontend
npm install
npm start
```

Abre <http://localhost:4260> e ingresa con `ADMIN_USUARIO` / `ADMIN_CLAVE`, o usa **Crear cuenta** en la pantalla de ingreso (cédula validada; la cuenta queda como taquillero). El front solo usa la API
REST (`/api/v1`); `proxy.conf.json` reenvía `/api` al puerto 8095.

- **Cartelera**: CRUD completo de películas, búsqueda, filtro por género, paginación; el director se elige de un select (tabla relacionada).
- **Reservas**: formulario con `FormArray` (1 a 5 películas), cancelación con recargo.
- **Clientes** y **Directores**: listado e inscripción.
- **Carga CSV**: una pestaña por **cada tabla de la base**: `director`, `pelicula`, `cliente`, `reserva` + `reserva_detalle` y `usuario` (esta solo para el administrador). En reservas, cada fila es una película reservada y las filas con el mismo `codigo` forman una reserva que se guarda en una sola transacción (el cliente va por cédula y la película por código; un lote nunca parte una reserva). Sube el archivo (arrastrar o elegir; detecta `,` `;` o tabulación y UTF-8/Excel). Se envía por lotes configurables y muestra: barra de progreso, filas procesadas, guardadas, con errores, **tiempo total**, **tiempo en el servidor** (medido en el backend al guardar en PostgreSQL), filas por segundo y una tabla de **tiempo por lote**. Cada fila rechazada aparece con su **línea del archivo** y el motivo, y se puede descargar como CSV. Hay **notificaciones** cuando un lote trae errores, si se cae la conexión y al terminar. Archivos de ejemplo con filas buenas y malas en [`docs/csv/`](csv) y descargables desde la pantalla (el de reservas se genera con fechas a partir de hoy; el de `docs/csv` tiene fechas fijas que hay que actualizar). Orden recomendado: directores → películas → clientes → reservas. Cargar usuarios es más lento a propósito: cada contraseña se cifra con PBKDF2.
- **Usuarios** (solo aparece para el administrador; ruta protegida con `adminGuard` y 403 en el backend): registro del personal con **validación de la cédula** (módulo 10, provincia 01–24, tercer dígito < 6) mientras se escribe, contraseña de 8+ caracteres con letra y número, confirmación, rol y activar/desactivar cuentas.

Diseño: tema oscuro (fondo carbón, acento violeta/índigo), barra superior fija, cifras resumen y películas en tarjetas con portada de color por género. Los estilos globales están en `src/styles.css` (variables CSS).

Validación en tres barreras:

1. **Angular**: `FormGroup` + `Validators` + validadores propios (código EAN-13, cédula, plazo, películas repetidas, contraseña segura, confirmación). Cada campo muestra su mensaje y *Guardar* queda desactivado mientras el formulario es inválido.
2. **Spring**: `@Valid` + Bean Validation (`@Codigo13`, `@Cedula`, `@Size`, `@Digits`…). El 400 trae el error por campo y el front lo pinta debajo del campo correspondiente (`core/errores.ts`), incluso en filas del `FormArray` (`detalles[1].cantidad`).
3. **PostgreSQL**: `UNIQUE` y `CHECK`. Si una violación llega a la base, `RestriccionesBd` la traduce a 409 (REST) o a SOAP Fault.

## 5. Simulador · Distribuidora Nacional de Cine

```powershell
cd simulador-distribuidora
npm start
```

Abre <http://localhost:4300>. Es una aplicación aparte, con su propio nombre y aspecto, que solo habla
con el Cine por SOAP (su `server.mjs` reenvía `/ws` al puerto 8095; con `BACKEND=http://otro:8095`
se cambia el destino).

- **Consultar película** por código.
- **Registrar película**: muestra los errores del SOAP Fault en cada campo. Los botones *Llenar con un ejemplo* / *datos inválidos* sirven para la demostración.
- **Carga masiva CSV**: lotes configurables, barra de progreso, estadísticas (filas, correctas, errores, tiempo total y del servidor, filas por segundo), tabla de filas rechazadas con su línea del archivo, descarga de errores y notificaciones. Hay un CSV de ejemplo con filas buenas y malas.
- **Mensajes SOAP**: cada sobre enviado y recibido, para copiarlo.

## 6. Colección de pruebas

- [`docs/insomnia-cine.json`](insomnia-cine.json): impórtala en Insomnia (*Import › From File*). En el entorno **Local** pon tu `clave` (la de `ADMIN_CLAVE`) y una `fecha_funcion` entre mañana y 30 días. Ejecuta primero *Login*: las demás peticiones toman el token de su respuesta. Incluye casos 201, 204, 400, 401, 403, 404, 409, el registro de usuarios con cédula, el rollback de la reserva y todos los sobres SOAP (válidos, inválidos y duplicados).
- [`docs/soap/`](soap): los mismos sobres SOAP como `.xml`, para SoapUI o `curl`.

## 7. Organización del código (backend)

```
edu.uio.cine
├── comun/        ApiError, excepciones, ManejadorErroresGlobal (@RestControllerAdvice), RestriccionesBd
├── validacion/   @Cedula, @Codigo13 y sus validadores
├── seguridad/    JwtService, JwtFiltro, PasswordHasher, CORS
├── auth/         login, administrador inicial y registro de usuarios (solo ADMIN)
├── director/  pelicula/  cliente/  reserva/
│     controller/ (delgado) → service/ (interfaz + Impl, inyección por constructor) → repository/ (interfaz + JDBC)
│     dto/ (Request con Bean Validation, Response) · model/
├── carga/        carga masiva CSV por REST: CargaMasivaController → CargaMasivaService (mismo Bean Validation y Services)
└── soap/         SoapConfig, DistribuidoraEndpoint, RegistroDistribuidora, FaultConDetalleResolver
```

## 8. Conclusión

Al adaptar mi proyecto a un sistema de gestión de cine, desde la base de datos hasta una solución full-stack funcional, comprendí la importancia de mantener una arquitectura desacoplada basada en capas y principios SOLID. Un mismo núcleo de negocio en Spring Boot atiende las peticiones internas mediante una API REST protegida con JWT (consumida por Angular) y las transacciones externas mediante un servicio web SOAP con contrato XSD (distribuidora.xsd), lo que demostró en la práctica cómo reutilizar los servicios y las validaciones sin duplicar reglas de negocio. La triple barrera de validación (formularios reactivos en Angular, Bean Validation con validadores propios de cédula y código EAN-13 en el backend, y restricciones UNIQUE/CHECK en PostgreSQL) mantiene la integridad de películas, clientes y reservas sin importar el canal de entrada. El mayor reto técnico fue la reserva de boletos como operación transaccional en JDBC: si una película no tiene boletos suficientes, toda la reserva se revierte con rollback y el error se traduce en un código HTTP coherente. También fue un desafío conectar el simulador de la Distribuidora Nacional de Cine por SOAP, con SOAP Faults detallados para los registros inválidos o duplicados, y la carga masiva por CSV con filas correctas e incorrectas. En la etapa final incorporé seguridad: las contraseñas se guardan con BCrypt y un salt único por usuario, el cierre de sesión revoca el token y la sesión se cierra sola después de 20 segundos de inactividad. Si volviera a desarrollar el proyecto desde cero, diseñaría primero el modelo entidad-relación y el contrato XSD del servicio SOAP, y escribiría las pruebas unitarias desde el inicio, para detectar antes los errores en lugar de depender solo de pruebas manuales en Insomnia y en el navegador.
