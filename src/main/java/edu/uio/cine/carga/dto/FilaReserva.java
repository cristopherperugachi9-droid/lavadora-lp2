package edu.uio.cine.carga.dto;

/**
 * Una fila del CSV de reservas = una línea de reserva_detalle.
 * Las filas con el mismo {@code codigo} forman una sola reserva (tabla reserva) y se guardan juntas en una
 * transacción: si una película no alcanza, no se guarda ninguna de esas filas.
 * El cliente se indica por cédula y la película por código, que es lo que la persona conoce.
 */
public record FilaReserva(
        int fila,
        String codigo,
        String cedulaCliente,
        String fechaFuncion,
        String codigoPelicula,
        String cantidad) {
}
