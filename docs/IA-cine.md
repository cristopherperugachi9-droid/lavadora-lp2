# Uso de inteligencia artificial

> Declaración de IA del **proyecto base** (cine). La del examen está en [IA.md](../IA.md).

Este documento declara con transparencia cómo se usó IA en el proyecto. Las secciones marcadas con
**✍️ Completa el estudiante** solo las puede escribir quien hizo el trabajo; no se deben llenar con texto
inventado.

## 1. Herramientas y versión

| Herramienta | Versión / modelo | Uso |
|---|---|---|
| Claude Code (aplicación de escritorio, pestaña Code) | modelo Claude Opus 5.5 (`claude-opus-5-5`) | Generación de código, pruebas en el navegador integrado, documentación |

## 2. Para qué se usó

- **Cambio de tema**: el proyecto se generó a partir del sistema de biblioteca (`biblioteca-lp2`), con la misma
  estructura (capas, carpetas, validación en tres barreras, JWT, SOAP, carga CSV y simulador), adaptado a un cine:
  libros → películas, autores → directores, lectores → clientes, préstamos → reservas de boletos,
  devolución con multa → cancelación con recargo, Red Nacional de Bibliotecas → Distribuidora Nacional de Cine.
- **Base de datos**: `bd.sql` con las tablas del cine, sus `CHECK`, `UNIQUE`, FK y datos de ejemplo; creación de
  la base `cine` en PostgreSQL y del archivo `.env` local cuando el login fallaba por falta de conexión.
- **Backend, front Angular y simulador**: mismas capas y pantallas que el proyecto base, con reglas propias del cine
  (código de película EAN-13, géneros de cine, año desde 1888, recargo por cancelación tardía, plazo de 30 días).
- **Front con temática de cine**: colores, cartelera con afiches y textos del cine, sin cambiar el backend.
- **Mejoras de seguridad**: contraseñas con BCrypt (salt propio por contraseña y migración de hashes PBKDF2 al
  iniciar sesión), `POST /auth/logout` con revocación del token y cierre automático de sesión tras 20 s de
  inactividad en Angular.
- **Pruebas**: pruebas unitarias con JUnit (`RecargoTest`, `PasswordHasherTest`, `AuthServiceImplTest`,
  `JwtServiceTest`), pruebas del login y de la inactividad en el navegador, y CSV con filas correctas e
  incorrectas en `docs/csv/correctos` y `docs/csv/incorrectos`.
- **Documentación**: README, colección de Insomnia, sobres SOAP de ejemplo y este archivo.

## 3. Prompts usados (copiados tal cual)

1. > revisa el proyecto de bibiloteca y su estructura y dame genera otra nueva carpeta de mi proyecto q es de un cine siguiendo la misma estructura de biblioteca hazlo directo y no expliques lo q estas haciendo para ahorro de tokens

2. > la base de datos no esta creada y me da error en la conexion con la base de datos revisa

3. > no cambies nada del backend solo cambia el fron y adaptalo a la tematica de cine

4. > ahora necesito que integres las siguientes mejoras de seguridad en el proyecto personal […] 1. Hash de contraseñas […] 2. Salt de seguridad […] 3. Cierre automático de sesión por inactividad […] 4. Integración y pruebas […] 5. Restricciones

   (La IA cambió PBKDF2 por BCrypt manteniendo el login de las cuentas antiguas, agregó el logout que revoca
   el token y el contador de 20 s en el front.)

5. > necesito que me ayudes revisando el proyecto ya que me asoman errores y no tengo acceso al querer iniciar desde el login

6. > necesito que tambien me des los archivos csv de datos para poder ingresar que tengas correctos e incorrectos

## 4. Qué generó la IA y qué modificó el estudiante

**Generado por la IA** (y revisado en pruebas):

- Todo el código inicial de backend, front y simulador, a partir de `biblioteca-lp2`; `bd.sql`; README; colección de Insomnia.
- Ejemplo concreto: la IA generó `JdbcReservaRepository.registrar`, que abre la transacción con
  `setAutoCommit(false)`, descuenta los boletos con `UPDATE … WHERE boletos_disponibles >= ?` y hace
  `rollback()` si una película no tiene boletos suficientes.

**✍️ Completa el estudiante.** Describe al menos un cambio que hiciste tú sobre el código generado: qué
archivo, qué estaba antes, qué pusiste y por qué.

> *Archivo:* … *Antes:* … *Después:* … *Motivo:* …

## 5. Errores de la IA detectados y cómo se corrigieron

| Error de la IA | Cómo se detectó | Corrección |
|---|---|---|
| Al renombrar el CSV de reservas, el código de la reserva y el de la película quedaron con el mismo nombre (`codigo`) en `FilaReserva`. | Error de compilación (`record component codigo is already defined`). | La columna de la película pasó a `codigoPelicula` / `codigo_pelicula`. |
| Al cambiar «libro» por «película», la tilde pasó a nombres de clases y variables de Java y TypeScript. | Error de compilación. | Los identificadores quedaron sin tilde (`pelicula`) y la tilde solo en los textos. |
| El reemplazo automático de textos convirtió frases como «del libro» en palabras mal escritas («dla»). | Revisión de los textos del front. | Se corrigieron a mano. |
| En la cartelera el año de estreno aparecía dos veces y el filtro de reservas decía «Activos»/«Activo». | Revisión en el navegador. | Se quitó el año repetido y se cambió a «Activas»/«Activa». |
| Al probar el front en el puerto 4210 el login respondía 403, porque el backend solo acepta los orígenes 4200 y 4300 (CORS). | Prueba en el navegador. | Se usó un proxy solo para la prueba; el backend no cambió. |
| Dejó un backend de prueba corriendo en el puerto 8080; al arrancar desde IntelliJ salía «Port 8080 was already in use» y el login decía que no había conexión. | Captura de pantalla del estudiante. | Se detuvo ese proceso. |
| Tras agregar BCrypt, IntelliJ marcaba `package org.springframework.security.crypto.bcrypt does not exist` porque no había recargado el `pom.xml`; el import se cambió por error a `bcryptd` y dejó de compilar también con Maven. | Captura de IntelliJ y `mvn spring-boot:run`. | Se restauró el import correcto y se recargó Maven (*Reload All Maven Projects*). |
| Las cédulas que generó para las pruebas de registro tenían el dígito verificador equivocado. | El registro respondió 400 «dígito verificador incorrecto». | Se recalcularon con el algoritmo módulo 10. |

## 6. Partes hechas sin IA

* **Definición del dominio y reglas de negocio:** Elección del tema de gestión de cine para adaptar el proyecto de biblioteca, definición de las entidades principales (`directores`, `peliculas`, `clientes`, `reservas`, `usuarios`), las reglas de disponibilidad de boletos y de recargo por cancelación tardía, y la lógica de integración externa con el simulador de la Distribuidora Nacional de Cine.

* **Decisiones sobre el alcance de los cambios:** Mantener el backend sin cambios al adaptar el front a la temática de cine y definir los requisitos de seguridad (hash BCrypt con salt, cierre de sesión tras 20 segundos de inactividad, sin cambiar el diseño visual ni eliminar funcionalidades).

* **Configuración del entorno local y despliegue:** Configuración del proyecto en IntelliJ IDEA, recarga de las dependencias de Maven, configuración de las variables de entorno locales (`.env`) y levantamiento independiente de los tres servicios (backend en Spring Boot, frontend en Angular y servidor Node.js del simulador SOAP).

* **Pruebas manuales y control de versiones:** Pruebas del inicio de sesión y de las pantallas en el navegador, detección y reporte de los errores de conexión y de compilación con capturas de pantalla, y creación del repositorio en GitHub con el primer commit.

* **Ajustes visuales y documentación final:** Revisión de los estilos del frontend con la temática de cine, verificación del modelo entidad-relación (`docs/modelo-er.svg`) frente al esquema SQL y revisión de la conclusión final del `README.md`.
