package edu.uio.cine.carga.dto;

/** Una fila del CSV de clientes. {@code fila} es el número de línea del archivo. */
public record FilaCliente(
        int fila,
        String cedula,
        String nombre,
        String apellido,
        String correo,
        String telefono) {
}
