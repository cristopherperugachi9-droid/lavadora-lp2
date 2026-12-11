package edu.uio.cine.cliente.service;

import edu.uio.cine.cliente.dto.ClienteRequest;
import edu.uio.cine.cliente.dto.ClienteResponse;

import java.util.List;

public interface ClienteService {

    List<ClienteResponse> listar(String texto);

    ClienteResponse buscarPorId(long id);

    ClienteResponse crear(ClienteRequest datos);
}
