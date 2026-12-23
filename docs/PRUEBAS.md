# Pruebas ejecutadas

Hechas el 23/12/2026 por Claude Code en el equipo del estudiante (PostgreSQL 18.1, JDK 26, Node 24).
La colección se importó en Insomnia 13.5 y la IA envió ahí 21 de las 25 peticiones, con el código esperado. Las otras 4
(login de administrador, crear operador y los dos DELETE de administrador) solo se enviaron con un script. No se probó SoapUI.

| Área | Qué se comprobó | Resultado |
|---|---|---|
| Base de datos | `bd.sql` sobre una base vacía y repetido; 5 filas por tabla; PK, FK, UNIQUE, NOT NULL y CHECK con 13 inserciones o borrados inválidos | Todos los inválidos fueron rechazados |
| Unitarias | `mvn test`: 86 pruebas (51 del proyecto base y 35 nuevas) | 86 correctas |
| REST | Crear, listar, buscar, editar y eliminar; 400, 404 y 409 | Códigos esperados |
| Regla de negocio | Al crear, al editar hacia una bahía ocupada, y edición sin conflicto propio | Correcto |
| Concurrencia | 20 rondas de 12 registros simultáneos en la misma bahía; 10 rondas de 12 con el mismo código | Siempre un 201 y once 409 |
| Seguridad | 401 en las 6 rutas sin token, con token alterado y con la URL codificada; 403 al eliminar como operador | Correcto |
| SOAP | WSDL, código existente, inexistente (Fault), vacío (Fault), sin token (401) y por `/ws/cine` sin token | Correcto |
| Colección | Las 25 peticiones de `insomnia-lavadora.json`, en orden | 25 con el código esperado |
| Navegador | Validación por campo, Guardar deshabilitado, 409 por código y por bahía, registrar, editar, confirmar y eliminar; operador sin botón Eliminar; vista móvil | Correcto |
| Proyecto base | Cartelera del cine, su API y su WSDL | Siguen funcionando |

El 400 que devuelve el backend no se puede provocar desde el formulario, porque el navegador valida antes las
mismas reglas. Se comprobó por la API; el formulario lo mostraría por el mismo camino que el 409.
