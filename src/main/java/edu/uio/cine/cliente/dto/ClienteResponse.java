package edu.uio.cine.cliente.dto;

import edu.uio.cine.cliente.model.Cliente;

import java.time.LocalDate;

public record ClienteResponse(Long id, String cedula, String nombre, String apellido, String correo, String telefono,
                             LocalDate fechaRegistro, int reservasActivos) {

    public static ClienteResponse de(Cliente l, int reservasActivos) {
        return new ClienteResponse(l.id(), l.cedula(), l.nombre(), l.apellido(), l.correo(), l.telefono(),
                l.fechaRegistro(), reservasActivos);
    }
}
