# Uso de inteligencia artificial

Este documento declara con transparencia cómo se usó IA en el proyecto. Las secciones marcadas con
**✍️ Completa el estudiante** solo las puede escribir quien hizo el trabajo; no se deben llenar con texto
inventado.

## 1. Herramientas y versión

| Herramienta | Versión / modelo | Uso |
|---|---|---|
| Claude Code (aplicación de escritorio, pestaña Code) | modelo Claude Opus 5.5 (`claude-opus-5-5`) | Generación de código, pruebas y documentación |

## 2. Para qué se usó

- **Cambio de tema**: el proyecto se generó a partir del sistema de biblioteca (`biblioteca-lp2`), con la misma
  estructura (capas, carpetas, validación en tres barreras, JWT, SOAP, carga CSV y simulador), adaptado a un cine:
  libros → películas, autores → directores, lectores → clientes, préstamos → reservas de boletos,
  devolución con multa → cancelación con recargo, Red Nacional de Bibliotecas → Distribuidora Nacional de Cine.
- **Base de datos**: `bd.sql` con las tablas del cine, sus `CHECK`, `UNIQUE`, FK y datos de ejemplo.
- **Backend, front Angular y simulador**: mismas capas y pantallas que el proyecto base, con reglas propias del cine
  (código de película EAN-13, géneros de cine, año desde 1888, recargo por cancelación tardía).
- **Pruebas**: pruebas unitarias con JUnit adaptadas (incluida `RecargoTest`) y compilación del front.
- **Documentación**: README, colección de Insomnia, sobres SOAP y CSV de ejemplo.
- **Mejoras de seguridad**: contraseñas con BCrypt (salt propio por contraseña y migración de hashes PBKDF2 al
  iniciar sesión), `POST /auth/logout` con revocación del token y cierre automático de sesión tras 20 s de
  inactividad en Angular; pruebas `PasswordHasherTest`, `AuthServiceImplTest` y `JwtServiceTest`.

## 3. Prompts usados (copiados tal cual)

1. > revisa el proyecto de bibiloteca y su estructura y dame genera otra nueva carpeta de mi proyecto q es de un cine siguiendo la misma estructura de biblioteca hazlo directo y no expliques lo q estas haciendo para ahorro de tokens

## 4. Qué generó la IA y qué modificó el estudiante

**Generado por la IA**: todo el código y la documentación de esta carpeta, a partir de `biblioteca-lp2`.

**✍️ Completa el estudiante.** Describe al menos un cambio que hiciste tú sobre el código generado: qué
archivo, qué estaba antes, qué pusiste y por qué. Ejemplo de formato:

> *Archivo:* … *Antes:* … *Después:* … *Motivo:* …

## 5. Errores de la IA detectados y cómo se corrigieron

| Error de la IA | Cómo se detectó | Corrección |
|---|---|---|
| Al renombrar el CSV de reservas, el código de la reserva y el de la película quedaron con el mismo nombre (`codigo`) en `FilaReserva`. | Error de compilación (`record component codigo is already defined`). | La columna de la película pasó a `codigoPelicula` / `codigo_pelicula`. |

## 6. Partes hechas sin IA

**✍️ Completa el estudiante.** Indica qué partes hiciste o decidiste sin ayuda de la IA.
