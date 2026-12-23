package edu.uio.cine.comun;

import java.sql.SQLException;
import java.util.Map;

/**
 * Tercera barrera de validación: traduce una violación de UNIQUE, CHECK o FK de PostgreSQL
 * a un error que el cliente entiende (409 en REST, rechazo en la respuesta SOAP).
 * Normalmente el Service ya lo detecta antes; esto cubre lo que se cuela (por ejemplo,
 * dos peticiones simultáneas con el mismo código).
 */
public final class RestriccionesBd {

    private static final String UNICO = "23505";
    private static final String CLAVE_FORANEA = "23503";
    private static final String CHECK = "23514";

    /** Nombre de la restricción en bd.sql → campo y mensaje para el usuario. */
    private static final Map<String, String[]> MENSAJES = Map.ofEntries(
            Map.entry("uq_pelicula_codigo", new String[]{"codigo", "Ya existe una película con ese código."}),
            Map.entry("ck_pelicula_codigo", new String[]{"codigo", "El código debe tener 13 dígitos."}),
            Map.entry("ck_pelicula_anio", new String[]{"anioEstreno", "El año debe estar entre 1888 y 2100."}),
            Map.entry("ck_pelicula_genero", new String[]{"genero", "El género no existe."}),
            Map.entry("ck_pelicula_precio", new String[]{"precioEntrada", "El precio no puede ser negativo."}),
            Map.entry("ck_pelicula_total", new String[]{"boletosTotal", "Los boletos deben estar entre 0 y 1000."}),
            Map.entry("ck_pelicula_disponible", new String[]{"boletosTotal", "No hay boletos disponibles suficientes."}),
            Map.entry("uq_director_nombre", new String[]{"nombre", "Ya existe un director con ese nombre."}),
            Map.entry("uq_cliente_cedula", new String[]{"cedula", "Ya existe un cliente con esa cédula."}),
            Map.entry("uq_cliente_correo", new String[]{"correo", "Ya existe un cliente con ese correo."}),
            Map.entry("ck_reserva_plazo", new String[]{"fechaFuncion", "El plazo debe ser de 1 a 30 días."}),
            Map.entry("uq_detalle_pelicula", new String[]{"detalles", "Una película no puede repetirse en la misma reserva."}),
            Map.entry("uq_usuario_username", new String[]{"username", "Ese nombre de usuario ya existe."}),
            Map.entry("uq_usuario_cedula", new String[]{"cedula", "Ya existe un usuario con esa cédula."}),
            Map.entry("ck_usuario_cedula", new String[]{"cedula", "La cédula debe tener 10 dígitos."}),
            // Módulo lavadora (bd.sql)
            Map.entry("uq_turno_codigo", new String[]{"codigo", "Ya existe un turno con ese código."}),
            Map.entry("uq_turno_bahia_en_proceso", new String[]{"bahiaId", "No se puede asignar este turno porque la bahía seleccionada ya tiene un vehículo en proceso de lavado."}),
            Map.entry("fk_turno_bahia", new String[]{"bahiaId", "La bahía elegida no existe."}),
            Map.entry("ck_turno_codigo", new String[]{"codigo", "El código debe tener el formato LVD-0001."}),
            Map.entry("ck_turno_placa", new String[]{"placa", "La placa debe tener el formato AAA-1234."}),
            Map.entry("ck_turno_cliente", new String[]{"clienteNombre", "El nombre del cliente es demasiado corto."}),
            Map.entry("ck_turno_minutos", new String[]{"minutos", "Los minutos deben estar entre 10 y 240."}),
            Map.entry("ck_turno_estado", new String[]{"estado", "El estado debe ser EN_PROCESO o TERMINADO."}));

    private RestriccionesBd() {
    }

    /** true si la causa es que falta una tabla (42P01) o una columna (42703): bd.sql no se ejecutó o es de otra versión. */
    public static boolean faltaEsquema(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException s && ("42P01".equals(s.getSQLState()) || "42703".equals(s.getSQLState()))) {
                return true;
            }
        }
        return false;
    }

    /** Devuelve la excepción de negocio equivalente, o null si no es una violación de restricción. */
    public static RuntimeException traducir(SQLException e) {
        String estado = e.getSQLState();
        if (!UNICO.equals(estado) && !CHECK.equals(estado) && !CLAVE_FORANEA.equals(estado)) {
            return null;
        }
        String detalle = e.getMessage() == null ? "" : e.getMessage();
        for (Map.Entry<String, String[]> m : MENSAJES.entrySet()) {
            if (detalle.contains(m.getKey())) {
                return new ConflictoException(m.getValue()[0], m.getValue()[1]);
            }
        }
        if (CLAVE_FORANEA.equals(estado)) {
            return new ConflictoException("El registro está relacionado con otros datos y no se puede modificar así.");
        }
        return new ConflictoException("Los datos no cumplen una regla de la base de datos.");
    }
}
