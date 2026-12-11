package edu.uio.cine.cliente.model;

import java.time.LocalDate;

public record Cliente(Long id, String cedula, String nombre, String apellido, String correo, String telefono,
                     LocalDate fechaRegistro) {
}
