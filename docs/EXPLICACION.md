# Explicación del código

Rutas de Java desde `src/main/java/edu/uio/cine/`; las del front desde `frontend/src/app/`.

## 1. Qué hace cada capa

| Capa | Clase | Responsabilidad |
|---|---|---|
| Controller | `lavadora/controller/TurnoController` | Traduce HTTP: recibe el JSON, llama al Service y elige el código (201, 200, 204). No tiene reglas. |
| DTO | `lavadora/dto/TurnoRequest`, `TurnoResponse` | Lo que entra (con validaciones) y lo que sale (con nombre y tarifa de la bahía). La entidad nunca se expone. |
| Service | `lavadora/service/TurnoServiceImpl` | Reglas de negocio y transacciones. |
| Repository | `lavadora/repository/JdbcTurnoRepository` | Solo SQL. |
| Model | `lavadora/model/Turno`, `Bahia`, `EstadoTurno` | Los datos de las tablas. |

El Controller recibe la **interfaz** `TurnoService` por el constructor. Spring crea `TurnoServiceImpl` y se la
entrega (inyección de dependencias). Por eso en `TurnoServiceImplTest` se puede usar el mismo Service con
repositorios en memoria, sin base de datos.

## 2. Recorrido de un registro

1. `turno-form.component.ts` envía `POST /api/v1/turnos`; `core/auth.interceptor.ts` le agrega el token.
2. `proxy.conf.json` reenvía `/api` del puerto 4260 al 8095.
3. `seguridad/JwtFiltro` comprueba el token. Si no vale, responde 401 y no se llega al Controller.
4. `@Valid` revisa `TurnoRequest`. Si algo falla, responde 400 con un mensaje por campo.
5. `TurnoServiceImpl.crear` abre la transacción, aplica las reglas y guarda.
6. El Controller responde 201 con la cabecera `Location`.

## 3. La regla de negocio

> Una bahía no puede tener dos turnos `EN_PROCESO` al mismo tiempo.

Está en `TurnoServiceImpl.validarReglas`, que usan tanto `crear` como `actualizar`:

```java
if (estado == EstadoTurno.EN_PROCESO && turnos.existeEnProceso(bahia.id(), id)) {
    throw new ConflictoException("bahiaId", "No se puede asignar este turno porque …");
}
```

- Un turno `TERMINADO` no entra al `if`: puede haber muchos en la misma bahía.
- `id` es el turno que se edita. El SQL lo excluye con `AND id <> :turnoId`, así no choca consigo mismo.
- `ConflictoException` se convierte en 409 en `comun/ManejadorErroresGlobal`.

**¿Y si llegan dos peticiones a la vez?** Sin protección, las dos verían la bahía libre y las dos guardarían.

- `@Transactional` y `SELECT … FOR UPDATE` (`JdbcBahiaRepository.buscarYBloquear`) bloquean la fila de la bahía.
  La segunda petición espera a que la primera termine y entonces ya ve su turno: recibe 409.
- Última barrera, en `bd.sql`: un índice único **parcial**, que solo mira los turnos en proceso.

```sql
CREATE UNIQUE INDEX uq_turno_bahia_en_proceso ON turno (bahia_id) WHERE estado = 'EN_PROCESO';
```

## 4. Tres barreras de validación

| Barrera | Dónde | Resultado |
|---|---|---|
| Navegador | `Validators` y `formato(...)` en `turno-form.component.ts` | Mensaje bajo el campo y Guardar deshabilitado |
| Backend | Anotaciones de `TurnoRequest` con `@Valid` | 400 con errores por campo |
| PostgreSQL | `UNIQUE`, `CHECK` y `FOREIGN KEY` de `bd.sql` | `comun/RestriccionesBd` lo traduce a 409, no a 500 |

La primera es comodidad; la segunda es la obligatoria, porque a la API se la puede llamar sin el navegador.
Que la bahía exista no se puede saber con una anotación: lo comprueba el Service y responde 400 en `bahiaId`.

## 5. REST

Cada URL es un recurso y el método HTTP dice qué hacer: `GET` lee, `POST` crea, `PUT` reemplaza y `DELETE` elimina.
400 significa datos mal escritos, 404 que no existe y 409 que los datos están bien, pero chocan con lo que ya hay guardado.

## 6. SOAP

- `resources/wsdl/turnos.xsd` es el contrato. De él, `TurnoSoapConfig` genera el WSDL.
- `TurnoEndpoint` equivale al Controller. `@PayloadRoot` elige el método según el elemento XML recibido.
- Llama a `turnoService.buscarPorCodigo`, el **mismo Service** que usa REST.
- Si el código no existe, `SolicitudSoapInvalidaException` (anotada con `@SoapFault`) sale como SOAP Fault.

Spring-WS elige el método por el XML y no por la URL. Por eso `exigirAutenticado()` vuelve a comprobar el usuario:
sin eso, el mismo mensaje enviado a `/ws/cine`, que es pública, devolvería datos sin token.

## 7. Seguridad

- **Autenticación (401):** `JwtFiltro` verifica la firma y el vencimiento del token, y deja el usuario en la petición.
- **Autorización (403):** `TurnoServiceImpl.eliminar` exige el rol `ADMIN`.
- El front oculta Eliminar con `esAdmin()`, pero solo es apariencia: quien protege es el backend.
- Las claves se guardan con BCrypt (`seguridad/PasswordHasher`, del proyecto base).
- El SQL usa parámetros (`:codigo`), nunca texto concatenado: evita la inyección SQL.

## 8. Front

- `turnos.component.ts` carga turnos y bahías, y calcula los indicadores con `computed()` a partir de esos datos.
- `turno-form.component.ts` sirve para crear y editar: si recibe un `turno`, rellena el formulario y usa `PUT`.
- `core/errores.ts` toma el `ApiError` y pone cada mensaje en su campo.

## 9. Cambios pequeños para practicar sin IA

| Cambio | Dónde se toca |
|---|---|
| Máximo de 180 minutos | `@Max` en `TurnoRequest`, `Validators.max` y `max` en `turno-form.component.ts`, `ck_turno_minutos` y su mensaje en `RestriccionesBd` |
| Cambiar el mensaje del 409 | `TurnoServiceImpl.validarReglas` y `RestriccionesBd` |
| Ordenar el listado por código | `ORDER BY` en `JdbcTurnoRepository.listar` |
| Permitir eliminar solo turnos terminados | `TurnoServiceImpl.eliminar`: buscar el turno y lanzar `ConflictoException` |
| Devolver la tarifa de la bahía con otro nombre | `TurnoResponse`, `turno.modelo.ts` y la tabla en `turnos.component.ts` |
