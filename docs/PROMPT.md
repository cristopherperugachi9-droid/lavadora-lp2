# Prompt principal, copiado tal como se envió a Claude Code

(Solo se acortó la ruta local de los dos PDF adjuntos.)

````text
@"2 - Rubrica_Supletorio_LP2.pdf" @"0 - Supletorio_LP2_ESTUDIANTES.pdf"

PROMPT MAESTRO — DESARROLLO COMPLETO DEL PROYECTO LAVADORA DE AUTOS: SISTEMA DE TURNOS DE LAVADO
Actúa como un ingeniero de software senior, arquitecto de software y especialista en desarrollo web empresarial, Java, Spring Boot, Jakarta EE, PostgreSQL, servicios REST, SOAP, seguridad y diseño de interfaces modernas.
Necesito que desarrolles un proyecto de software completo, funcional, organizado y correctamente implementado llamado:
LAVADORA DE AUTOS — SISTEMA DE TURNOS DE LAVADO
El proyecto debe cumplir estrictamente con los requisitos de los dos documentos oficiales que adjunto:

1. `2 - Rubrica_Supletorio_LP2.pdf`
2. `0 - Supletorio_LP2_ESTUDIANTES.pdf`

Estos documentos son la fuente principal de los requisitos. No debes omitir, modificar ni reemplazar ningún requisito oficial.
1. OBJETIVO GENERAL
Desarrollar un sistema web para administrar los turnos de lavado de vehículos en una lavadora de autos.
El sistema debe permitir registrar vehículos, administrar sus turnos de lavado, asignar bahías, consultar información, actualizar estados y controlar que una bahía no tenga dos turnos en proceso simultáneamente.
Debe ser un sistema funcional de principio a fin, con frontend, backend, base de datos, API REST, servicio SOAP y seguridad.
No quiero solamente un diseño visual, una demostración o una plantilla. Necesito una implementación real que pueda ejecutarse y probarse.
2. PRIMER PASO: ANALIZAR EL PROYECTO BASE
Antes de modificar o generar código:

1. Analiza todos los archivos del proyecto que te proporcionaré.
2. Identifica la estructura de carpetas.
3. Identifica el lenguaje, framework y versión utilizados.
4. Identifica cómo funciona el backend.
5. Identifica cómo funciona el frontend.
6. Identifica la conexión a PostgreSQL.
7. Identifica el sistema de autenticación y autorización.
8. Identifica los roles existentes.
9. Revisa los patrones de arquitectura y convenciones utilizadas.
10. Identifica las clases, configuraciones y componentes que pueden reutilizarse.

IMPORTANTE:

* Si el proyecto utiliza Spring Boot, continúa con Spring Boot.
* Si utiliza Jakarta EE, respeta Jakarta EE.
* Si utiliza Angular, React o Vue, conserva el framework existente.
* No cambies tecnologías innecesariamente.
* No elimines funcionalidades existentes.
* No dañes el login ni la conexión a PostgreSQL.
* No reemplaces la autenticación existente por una autenticación ficticia.
* No inventes dependencias, clases o configuraciones que no hayas comprobado.
* No reutilices código de otros proyectos.

El nuevo módulo debe encontrarse en un paquete independiente del backend y una ruta independiente del frontend.
Si falta información indispensable, explícala antes de tomar decisiones.
3. REQUISITOS FUNCIONALES DEL PROYECTO
El proyecto representa una lavadora de autos que administra turnos de lavado mediante diferentes bahías.
Entidad relacionada: BAHÍA
Crear la tabla `bahia` con los siguientes campos:

* `id`: BIGINT, clave primaria autogenerada.
* `nombre`: VARCHAR, obligatorio y UNIQUE.
* `tarifa`: NUMERIC(10,2), obligatorio y mayor que cero.

La bahía representa el espacio físico donde se realiza el lavado del vehículo.
Entidad principal: TURNO
Crear la tabla `turno` con los siguientes campos:

* `id`: BIGINT, clave primaria autogenerada.
* `codigo`: VARCHAR, obligatorio y UNIQUE. Formato de ejemplo: LVD-0001.
* `placa`: VARCHAR, obligatoria, con formato AAA-1234.
* `cliente_nombre`: VARCHAR, obligatorio.
* `fecha_ingreso`: TIMESTAMP, obligatorio.
* `minutos`: INTEGER, obligatorio, entre 10 y 240.
* `estado`: VARCHAR, obligatorio. Valores permitidos: EN_PROCESO y TERMINADO.
* `bahia_id`: BIGINT, clave foránea que referencia a `bahia(id)`.

No agregues estados adicionales que contradigan los documentos oficiales.
4. REGLA DE NEGOCIO OBLIGATORIA
Implementa correctamente la siguiente regla:
Una bahía no puede tener dos turnos con estado `EN_PROCESO` al mismo tiempo.
Ejemplo:

* Bahía 1 tiene un turno EN_PROCESO.
* Se intenta registrar otro turno EN_PROCESO en Bahía 1.
* El sistema debe rechazar la operación.
* El backend debe devolver HTTP 409 Conflict.
* Debe mostrarse un mensaje comprensible.

Ejemplo de mensaje:
"No se puede asignar este turno porque la bahía seleccionada ya tiene un vehículo en proceso de lavado."
Consideraciones:

* La regla debe implementarse en la capa Service.
* Debe funcionar al crear y editar turnos.
* Debe permitir registrar varios turnos TERMINADO en la misma bahía.
* Debe permitir registrar un nuevo turno EN_PROCESO cuando el anterior ya esté TERMINADO.
* Al editar un turno, no debe considerarse a sí mismo como un conflicto.
* Debe evitarse que dos solicitudes simultáneas puedan ocupar incorrectamente la misma bahía.
* Utiliza transacciones y mecanismos de protección de concurrencia apropiados.
* Si utilizas una restricción adicional en PostgreSQL, debe ser compatible con el modelo oficial de dos tablas.
* Los conflictos de integridad deben convertirse en HTTP 409, nunca en errores 500.

5. BASE DE DATOS POSTGRESQL — R1
Crear un archivo:
`bd.sql`
Debe permitir crear las dos tablas desde cero.
Requisitos obligatorios:

* PRIMARY KEY BIGINT GENERATED ALWAYS AS IDENTITY.
* FOREIGN KEY con REFERENCES.
* NOT NULL.
* UNIQUE para los campos correspondientes.
* CHECK para los rangos numéricos.
* CHECK para los estados permitidos.
* Tipos de datos correctos.
* Restricciones coherentes con el modelo.

Incluir cinco registros iniciales en `bahia` y cinco registros iniciales en `turno`.
Los registros de ejemplo deben ser coherentes y no infringir la regla de negocio.
El script debe ejecutarse desde cero sin errores.
No dependas de registros creados manualmente.
6. BACKEND — API REST EN CAPAS (R2)
Implementar el backend respetando la arquitectura del proyecto existente.
La organización debe seguir:
Controller → Service → Repository.
Requisitos:

* Controller delgado.
* Interfaz Service.
* Implementación del Service.
* Inyección de dependencias por constructor.
* Repository independiente.
* DTO de entrada.
* DTO de salida.
* Validaciones.
* Manejo centralizado de excepciones.
* Reutilización del ApiError del proyecto base.

La API principal debe utilizar:
`/api/v1/turnos`
Implementar CRUD completo:

* POST: registrar turno.
* GET: listar turnos.
* GET: consultar turno por ID.
* PUT: actualizar turno.
* DELETE: eliminar turno.

Códigos HTTP obligatorios:

* 201 Created, incluyendo Location.
* 200 OK.
* 204 No Content.
* 400 Bad Request.
* 404 Not Found.
* 409 Conflict.

También debe existir un mecanismo para consultar las bahías y cargar sus datos en el frontend.
Implementar, como mínimo, un endpoint protegido para listar las bahías disponibles.
La respuesta del listado de turnos debe incluir el nombre de la bahía relacionada, no solamente su ID.
No expongas directamente las entidades de persistencia en las respuestas REST.
7. VALIDACIONES — R3
Implementar Bean Validation mediante anotaciones como:

* @NotBlank.
* @NotNull.
* @Size.
* @Pattern.
* @Positive.
* @Min.
* @Max.
* @Valid.

Validaciones específicas:

* Código obligatorio y con formato correcto.
* Placa con formato AAA-1234.
* Nombre del cliente obligatorio.
* Fecha de ingreso obligatoria.
* Minutos entre 10 y 240.
* Estado únicamente EN_PROCESO o TERMINADO.
* Bahía obligatoria y existente.
* Tarifa mayor que cero.
* Nombre de bahía único.

Los errores de validación deben responder HTTP 400 y proporcionar mensajes claros por campo.
Las restricciones de PostgreSQL deben actuar como última barrera de protección.
8. FRONTEND REACTIVO — R4
Desarrollar una interfaz moderna, profesional, intuitiva y completamente funcional.
Debe integrarse con el frontend existente y consumir la API REST real.
Pantalla principal
Debe incluir:

* Nombre del sistema: Lavadora de Autos.
* Panel de administración.
* Resumen de turnos.
* Total de turnos.
* Turnos en proceso.
* Turnos terminados.
* Bahías registradas.
* Tabla de turnos.
* Acciones para registrar, editar y eliminar.

Los indicadores deben calcularse a partir de datos reales.
Tabla de turnos
Mostrar:

* Código.
* Placa.
* Cliente.
* Fecha de ingreso.
* Minutos.
* Estado.
* Nombre de la bahía.
* Tarifa de la bahía, si está disponible en los datos relacionados.
* Acciones.

Formulario de registro y edición
Crear un formulario reactivo que contenga:

* Código.
* Placa.
* Nombre del cliente.
* Fecha de ingreso.
* Minutos.
* Estado.
* Selector de bahía.

El selector de bahía debe cargar los datos desde el backend.
Incluir:

* Validación por campo.
* Mensajes de error.
* Indicadores de campos obligatorios.
* Botón Guardar deshabilitado mientras existan errores.
* Mensajes de éxito.
* Mensajes de error 400.
* Mensajes de conflicto 409.
* Confirmación antes de eliminar.

El formulario debe funcionar tanto para registrar como para editar.
Diseño visual
Utiliza un diseño moderno relacionado con el sector automotriz.
Características:

* Apariencia profesional.
* Diseño limpio.
* Buena distribución de los elementos.
* Colores coherentes con una lavadora de autos.
* Tablas legibles.
* Formularios organizados.
* Iconografía apropiada.
* Diseño adaptable a diferentes pantallas.
* Estados visuales diferenciados.
* Notificaciones claras.

No sacrifiques funcionalidad por apariencia.
9. SEGURIDAD Y ROLES — R5
Reutilizar el sistema de autenticación del proyecto base.
No crear un sistema de autenticación independiente si ya existe uno funcional.
Todas las rutas del módulo deben requerir autenticación.
Comportamiento obligatorio:

* Usuario no autenticado: HTTP 401.
* Usuario autenticado sin permisos de administrador que intente eliminar: HTTP 403.
* Administrador: puede eliminar turnos.

La autorización debe comprobarse en el backend.
No es suficiente ocultar el botón Eliminar en el frontend.
El frontend debe mostrar u ocultar las acciones según los permisos del usuario, pero el backend debe ser quien garantice la seguridad.
Mantener el mecanismo de autenticación existente: HttpSession o JWT, según corresponda al proyecto.
10. SERVICIO SOAP — R6
Implementar un servicio SOAP real para consultar turnos mediante su código.
Nombre obligatorio de la operación:
`consultarTurnoPorCodigo(codigo)`
Utilizar:

* JAX-WS con @WebService, o
* Spring-WS.

La tecnología debe ser compatible con el backend existente.
El servicio debe:

1. Recibir un código de turno.
2. Consultar el turno correspondiente.
3. Utilizar el MISMO Service que utiliza la API REST.
4. Recuperar los datos reales de PostgreSQL.
5. Devolver la información del turno.
6. Mostrar un SOAP Fault cuando el código no exista.

El WSDL debe estar publicado y accesible mediante `?wsdl`, según la configuración de la tecnología utilizada.
No devolver datos estáticos ni duplicar la lógica de negocio.
Proporcionar un ejemplo de petición SOAP válida y otra para un código inexistente.
11. PRUEBAS Y VERIFICACIÓN
No quiero que simplemente generes código y afirmes que funciona.
Debes comprobar cada componente.
Pruebas de base de datos

* Ejecutar bd.sql desde cero.
* Verificar las dos tablas.
* Verificar las claves primarias.
* Verificar la clave foránea.
* Verificar UNIQUE.
* Verificar CHECK.
* Verificar los cinco registros de cada tabla.

Pruebas REST
Probar:

* Crear turno válido.
* Listar turnos.
* Consultar por ID existente.
* Consultar por ID inexistente.
* Editar turno.
* Eliminar turno.
* Placa incorrecta.
* Minutos fuera de rango.
* Código duplicado.
* Bahía inexistente.
* Conflicto por bahía ocupada.
* Error de autenticación.
* Error de autorización.

Pruebas SOAP
Probar:

* Consultar un código existente.
* Consultar un código inexistente.
* Verificar que devuelve información real.
* Verificar el SOAP Fault.
* Comprobar el WSDL.

Pruebas del frontend
Verificar:

* Listado.
* Registro.
* Edición.
* Eliminación.
* Selector de bahías.
* Validaciones.
* Mensajes 400 y 409.
* Permisos por rol.

No declares una prueba como exitosa si no fue ejecutada realmente.
12. EVIDENCIAS Y DOCUMENTACIÓN — R7
Crear los siguientes archivos:
README.md
Debe incluir:

* Nombre del proyecto.
* Descripción.
* Objetivo.
* Tecnologías utilizadas.
* Arquitectura.
* Estructura de carpetas.
* Requisitos para ejecutar.
* Configuración de PostgreSQL.
* Ejecución del backend.
* Ejecución del frontend.
* Endpoints REST.
* Operación SOAP.
* URL del WSDL.
* Usuarios de prueba por rol, únicamente si existen y han sido verificados.
* Instrucciones de pruebas.

IA.md
Crear un documento que permita declarar transparentemente el uso de inteligencia artificial.
Debe incluir:

1. Herramientas utilizadas y versiones.
2. Para qué se utilizó cada herramienta.
3. Prompts principales realmente utilizados.
4. Partes del proyecto asistidas por IA.
5. Cambios realizados al código generado.
6. Cómo se verificó el funcionamiento.
7. Errores o limitaciones detectados y cómo fueron corregidos.
8. Qué decisiones y código se realizaron sin IA.

No inventes pruebas, modificaciones ni decisiones humanas que no hayan ocurrido. Deja identificados los apartados que el estudiante debe completar con sus propias experiencias.
Colección de pruebas
Entregar:

* Colección de Insomnia o Postman para REST.
* Peticiones de prueba SOAP para SoapUI.
* Casos exitosos.
* Casos inválidos.
* Casos de seguridad.

13. CONTROL DE VERSIONES — GIT
El proyecto debe permitir cumplir con las evidencias solicitadas:

* Commit base: `base-supletorio`.
* Al menos tres commits adicionales con mensajes descriptivos.
* Etiqueta final: `examen-supletorio`.

No afirmes haber realizado un push si no tienes acceso al repositorio remoto y no lo has ejecutado.
Proponer una secuencia de commits clara y explicar los comandos necesarios.
14. ARQUITECTURA Y CALIDAD DEL CÓDIGO
El código debe cumplir estos criterios:

* Separación correcta de responsabilidades.
* Nombres descriptivos.
* Métodos pequeños y comprensibles.
* Manejo apropiado de excepciones.
* Validaciones en backend y frontend.
* Inyección de dependencias.
* Consultas seguras.
* Transacciones cuando correspondan.
* Sin duplicación innecesaria de lógica.
* Sin código innecesario.
* Sin dependencias incompatibles.
* Sin errores de compilación.
* Sin errores de ejecución.
* Sin datos ficticios en lugar de consultas reales.

No implementes funcionalidades que no sean necesarias para cumplir el proyecto y que puedan generar errores o complejidad adicional.
15. EXPLICACIÓN DEL CÓDIGO
Necesito que el proyecto sea comprensible para un estudiante de tercer nivel de Desarrollo de Software.
Por eso:

* Explica la función de cada capa.
* Explica qué hace cada clase importante.
* Explica los métodos principales.
* Explica las validaciones.
* Explica cómo funciona la regla de negocio.
* Explica cómo se conectan frontend y backend.
* Explica cómo funciona REST.
* Explica cómo funciona SOAP.
* Explica cómo se aplica la seguridad.

Incluye ejemplos de código relevantes y señala en qué archivo se encuentran.
No llenes el proyecto de comentarios innecesarios, pero sí utiliza comentarios donde ayuden a entender la lógica.
16. FORMA DE TRABAJO OBLIGATORIA
Desarrolla el trabajo siguiendo este orden:
FASE 1. Análisis
Revisa el proyecto base y los dos documentos oficiales. Presenta un resumen de la arquitectura y los requisitos identificados.
FASE 2. Planificación
Presenta la estructura de archivos y explica qué componentes vas a crear y cuáles vas a reutilizar.
FASE 3. Base de datos
Implementa bd.sql, las restricciones y los registros iniciales.
FASE 4. Backend
Implementa Repository, Service, DTO, Controller, validaciones, manejo de errores y seguridad.
FASE 5. SOAP
Implementa y verifica consultarTurnoPorCodigo.
FASE 6. Frontend
Implementa la interfaz, el listado y los formularios reactivos.
FASE 7. Integración
Comprueba que frontend, backend y PostgreSQL funcionen conjuntamente.
FASE 8. Pruebas
Ejecuta y documenta las pruebas REST, SOAP, base de datos, validaciones y seguridad.
FASE 9. Documentación
Genera README.md, IA.md y las colecciones de pruebas.
FASE 10. Entrega
Prepara el proyecto completo y verifica que pueda ejecutarse.
17. CONDICIONES FINALES IMPORTANTES
Quiero que seas extremadamente cuidadoso con la calidad del desarrollo.
No quiero:

* Un proyecto incompleto.
* Código de ejemplo que no funcione.
* Métodos vacíos.
* Endpoints ficticios.
* Datos estáticos para simular consultas.
* SOAP sin conexión real a la base de datos.
* Validaciones solamente visuales.
* Seguridad implementada solamente en el frontend.
* Errores ignorados.
* Archivos faltantes.
* Dependencias incompatibles.
* Cambios innecesarios en el proyecto base.

Si encuentras un error, corrígelo y vuelve a probar.
Si alguna parte no puede implementarse o verificarse, indícalo claramente y no simules que está terminada.
ENTREGA FINAL SOLICITADA:
Quiero recibir el proyecto completo con todos sus archivos, backend, frontend, base de datos, REST, SOAP, seguridad, documentación y pruebas.
Si tienes capacidad para generar archivos, entrega el proyecto en un archivo ZIP listo para descargar y ejecutar.
Antes de finalizar, realiza una revisión completa utilizando la rúbrica oficial como lista de comprobación.
El objetivo es que el proyecto cumpla todos los requisitos para alcanzar el nivel EXCELENTE de evaluación y que yo pueda comprender, ejecutar, probar y defender técnicamente el código.
PRIORIDAD ABSOLUTA: CORRECTITUD FUNCIONAL, CUMPLIMIENTO DE LA RÚBRICA, INTEGRACIÓN REAL Y CALIDAD DEL CÓDIGO.

 (toma el proyecta base de cine-Ip2)
````
