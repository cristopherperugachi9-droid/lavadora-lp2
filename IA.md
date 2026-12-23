# Declaración de uso de inteligencia artificial

Módulo: Lavadora de Autos, turnos de lavado (Tema 4). Las partes marcadas con **✍️ Completa el estudiante** solo las
puede escribir quien rinde el examen. La declaración del proyecto base está en [docs/IA-cine.md](docs/IA-cine.md).

## 1. Herramientas y versión

| Herramienta | Versión |
|---|---|
| Claude Code (aplicación de escritorio) | modelo Claude Opus 5.6 (`claude-opus-5-6`) |

**✍️ Completa el estudiante.** Si usaste otra herramienta (por ejemplo, para redactar el prompt), agrégala aquí.

## 2. Para qué se usó

Para analizar el proyecto base y los dos PDF oficiales, y para escribir el módulo completo: base de datos, backend,
SOAP, front, pruebas y documentación. También para ejecutar las pruebas y hacer los commits locales.

## 3. Prompts principales

El prompt completo, tal como se envió, está en [docs/PROMPT.md](docs/PROMPT.md). Terminaba con la indicación del proyecto base:

> (toma el proyecta base de cine-Ip2)

**✍️ Completa el estudiante.** Agrega los prompts que uses después de este.

## 4. Partes asistidas por IA

Todo el código del módulo lo generó la IA: `bd.sql`, el paquete `edu.uio.cine.lavadora`, `turnos.xsd`, la carpeta
`frontend/src/app/lavadora`, las pruebas nuevas, las colecciones, y los documentos. También los cambios en
archivos del proyecto base que lista el [README](README.md#9-estructura-del-módulo).

## 5. Qué se modificó del código generado

La propia IA corrigió su código tras probarlo (ver la sección 7). Eso no cuenta como modificación del estudiante.

**✍️ Completa el estudiante.** Describe al menos un cambio hecho por ti:

> *Archivo:* … *Antes:* … *Después:* … *Motivo:* …

## 6. Cómo se verificó

La IA ejecutó las pruebas de [docs/PRUEBAS.md](docs/PRUEBAS.md): `psql`, 86 pruebas unitarias, peticiones REST y SOAP
con casos inválidos, concurrencia y recorrido en el navegador. En Insomnia envió 21 de las 25 peticiones de la colección
(faltaron las que usan la clave de administrador y crear operador). Ahí apareció un error suyo: los identificadores cortos
de la colección rompían el paso del token al importar; lo corrigió. No usó SoapUI.

**✍️ Completa el estudiante.** Qué probaste tú en Insomnia, SoapUI, psql o el navegador, y qué resultado viste:

> …

## 7. Errores o limitaciones detectados y su corrección

| Error | Cómo se detectó | Corrección |
|---|---|---|
| `minutos: 45.7` se guardaba como 45 sin avisar. | Prueba REST con un decimal: respondió 201. | `accept-float-as-int=false` en `application.properties`: ahora es 400. |
| Con la URL codificada (`/%61pi/v1/turnos`) se listaban los turnos sin token. El fallo venía del `JwtFiltro` del proyecto base. | Prueba de seguridad: respondió 200 en lugar de 401. | El filtro compara la ruta ya decodificada. Prueba: `JwtFiltroTest`. |
| Al editar un turno, su propia bahía aparecía como «ocupada» en el select. | Revisión en el navegador. | `ocupadas` excluye el turno que se edita. |
| Los botones de la tabla quedaban cortados con 1024 px de ancho. | Captura de pantalla. | Menos espacio entre columnas en `tema.css`. |

**✍️ Completa el estudiante.** Si encuentras otro error, agrégalo.

## 8. Qué se decidió y escribió sin IA

Decisiones del estudiante que constan en la conversación: usar `cine-lp2` como proyecto base y pedir el alcance descrito en el prompt.

**✍️ Completa el estudiante.** Qué más decidiste o escribiste tú sin IA. Si no escribiste código, decláralo así:

> …
