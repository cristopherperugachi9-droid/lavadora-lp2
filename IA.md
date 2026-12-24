# Declaración de uso de inteligencia artificial

Módulo: Lavadora de Autos, turnos de lavado (Tema 4). Las partes en primera persona son respuestas del estudiante,
ordenadas y redactadas con ayuda de la IA. La declaración del proyecto base está en [docs/IA-cine.md](docs/IA-cine.md).

## 1. Herramientas y versión

| Herramienta | Versión |
|---|---|
| Claude Code (aplicación de escritorio) | modelo Claude Opus 5.6 (`claude-opus-5-6`) |
| ChatGPT | plan gratuito; no registré la versión del modelo |

## 2. Para qué se usó

**Claude Code:** para analizar el proyecto base y los dos PDF oficiales, y para escribir el módulo completo: base de datos, backend,
SOAP, front, pruebas y documentación. También para ejecutar las pruebas, hacer los commits, subirlos a GitHub y
explicarme el código para la defensa.

**ChatGPT:** para crear el prompt base con el que se generó el proyecto `lavadora-lp2`.

## 3. Prompts principales

El prompt completo, tal como se envió, está en [docs/PROMPT.md](docs/PROMPT.md). Terminaba con la indicación del proyecto base:

> (toma el proyecta base de cine-Ip2)

Después escribí estos, copiados tal como los envié:

> ayudame a levantar el proyecto en intelligent y las pruevas de insomia

> si el las rubricas que te pedi no esta esa parte no le hagas nada

> donde esta lo de cambiar el tiempo de cesion ?

> como verifico eso de los tokens en insomia

> puedes revisar insomia porque cambie algo y me daba otros errores

> como vea que las contraceñas esten encriptadas en base de datos

> Cambiar el mensaje del 409. comoo hago esooo

> ayudame a subir este nuevo proyeta al git hub

## 4. Partes asistidas por IA

Todo el código del módulo lo generó la IA: `bd.sql`, el paquete `edu.uio.cine.lavadora`, `turnos.xsd`, la carpeta
`frontend/src/app/lavadora`, las pruebas nuevas, las colecciones, y los documentos. También los cambios en
archivos del proyecto base que lista el [README](README.md#9-estructura-del-módulo).

## 5. Qué se modificó del código generado

La propia IA corrigió su código tras probarlo (ver la sección 7). Eso no cuenta como modificación del estudiante.

**Cambio 1.** Lo hice yo, después de preguntarle a la IA dónde estaba:

- **Archivo:** `frontend/src/app/core/inactividad.service.ts`
- **Antes:** `INACTIVIDAD_MS = 20_000` (20 segundos)
- **Después:** `INACTIVIDAD_MS = 60_000` (1 minuto)
- **Motivo:** la sesión se cerraba muy rápido.

La IA ajustó después el mensaje del login y el README, que todavía decían 20 segundos.

**Cambio 2.** Cambié el mensaje del 409 con un texto dado por la IA, para ver si el cambio se realizaba correctamente:

- **Archivo:** `src/main/java/edu/uio/cine/lavadora/service/TurnoServiceImpl.java`
- **Antes:** «No se puede asignar este turno porque la bahía seleccionada ya tiene un vehículo en proceso de lavado.»
- **Después:** «Esta bahía está ocupada. Elige otra o espera a que termine el lavado.»
- **Qué pasó:** al pegarlo, primero quedaron mal las comillas y luego borré una llave `}`. El backend no compilaba y el
  login daba error 500. La IA encontró la causa y puso la llave.

## 6. Cómo se verificó

La IA ejecutó las pruebas de [docs/PRUEBAS.md](docs/PRUEBAS.md): `psql`, 86 pruebas unitarias, peticiones REST y SOAP
con casos inválidos, concurrencia y recorrido en el navegador. En Insomnia envió 21 de las 25 peticiones de la colección
(faltaron las que usan la clave de administrador y crear operador). Ahí apareció un error suyo: los identificadores cortos
de la colección rompían el paso del token al importar; lo corrigió. No usó SoapUI.

Lo que probé yo:

- **En la página:** inicié sesión, creé un turno y creé usuarios.
- **En Insomnia:** envié peticiones de la colección. «Login administrador» me dio 401 porque no había puesto la clave
  real, y «Crear operador» me dio 409 porque la cédula ya estaba registrada.
- **En pgAdmin:** revisé las tablas y vi que las contraseñas están encriptadas.

## 7. Errores o limitaciones detectados y su corrección

| Error | Cómo se detectó | Corrección |
|---|---|---|
| `minutos: 45.7` se guardaba como 45 sin avisar. | Prueba REST con un decimal: respondió 201. | `accept-float-as-int=false` en `application.properties`: ahora es 400. |
| Con la URL codificada (`/%61pi/v1/turnos`) se listaban los turnos sin token. El fallo venía del `JwtFiltro` del proyecto base. | Prueba de seguridad: respondió 200 en lugar de 401. | El filtro compara la ruta ya decodificada. Prueba: `JwtFiltroTest`. |
| Al editar un turno, su propia bahía aparecía como «ocupada» en el select. | Revisión en el navegador. | `ocupadas` excluye el turno que se edita. |
| Los botones de la tabla quedaban cortados con 1024 px de ancho. | Captura de pantalla. | Menos espacio entre columnas en `tema.css`. |

Estos errores los encontró la IA. En mis pruebas no encontré otras fallas.

## 8. Qué se decidió y escribió sin IA

No escribí código sin IA: todo el código lo generó la IA, y los cambios que hice yo fueron con su guía.

Mis decisiones fueron usar `cine-lp2` como proyecto base, no agregar nada que la rúbrica no pida (por ejemplo, carga de
archivos CSV) y subir el tiempo de sesión a 1 minuto.
