package edu.uio.cine.comun;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Forma única de todas las respuestas de error del API REST.
 *
 * @param errores mensaje por campo (por ejemplo "codigo" → "Ya existe una película con ese código").
 *                El front lo usa para pintar cada error debajo de su campo.
 */
public record ApiError(
        OffsetDateTime fecha,
        int estado,
        String error,
        String mensaje,
        String ruta,
        Map<String, String> errores) {

    public static ApiError de(int estado, String error, String mensaje, String ruta, Map<String, String> errores) {
        return new ApiError(OffsetDateTime.now(), estado, error, mensaje, ruta, errores == null ? Map.of() : errores);
    }
}
