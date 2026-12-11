package edu.uio.cine.cliente.repository;

import edu.uio.cine.cliente.dto.ClienteResponse;
import edu.uio.cine.cliente.model.Cliente;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository {

    /** Clientes con su número de reservas activas, filtrados por nombre, apellido o cédula. */
    List<ClienteResponse> listar(String texto);

    Optional<Cliente> buscarPorId(long id);

    boolean existeCedula(String cedula);

    boolean existeCorreo(String correo);

    Cliente insertar(Cliente cliente);
}
