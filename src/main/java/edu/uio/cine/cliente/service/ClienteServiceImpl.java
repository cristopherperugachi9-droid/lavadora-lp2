package edu.uio.cine.cliente.service;

import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.RecursoNoEncontradoException;
import edu.uio.cine.cliente.dto.ClienteRequest;
import edu.uio.cine.cliente.dto.ClienteResponse;
import edu.uio.cine.cliente.model.Cliente;
import edu.uio.cine.cliente.repository.ClienteRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clientes;

    public ClienteServiceImpl(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    @Override
    public List<ClienteResponse> listar(String texto) {
        return clientes.listar(texto == null || texto.isBlank() ? null : texto.trim());
    }

    @Override
    public ClienteResponse buscarPorId(long id) {
        return clientes.buscarPorId(id).map(l -> ClienteResponse.de(l, 0))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un cliente con id " + id + "."));
    }

    @Override
    public ClienteResponse crear(ClienteRequest datos) {
        String cedula = datos.cedula().trim();
        String correo = datos.correo().trim().toLowerCase(Locale.ROOT);
        if (clientes.existeCedula(cedula)) {
            throw new ConflictoException("cedula", "Ya existe un cliente con esa cédula.");
        }
        if (clientes.existeCorreo(correo)) {
            throw new ConflictoException("correo", "Ya existe un cliente con ese correo.");
        }
        String telefono = datos.telefono() == null || datos.telefono().isBlank() ? null : datos.telefono().trim();
        Cliente guardado = clientes.insertar(new Cliente(null, cedula, datos.nombre().trim(), datos.apellido().trim(),
                correo, telefono, null));
        return ClienteResponse.de(guardado, 0);
    }
}
