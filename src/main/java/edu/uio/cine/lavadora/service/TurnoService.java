package edu.uio.cine.lavadora.service;

import edu.uio.cine.lavadora.dto.TurnoRequest;
import edu.uio.cine.lavadora.dto.TurnoResponse;
import edu.uio.cine.seguridad.UsuarioAutenticado;

import java.util.List;

/** Operaciones de los turnos. Lo usan el controller REST y el endpoint SOAP. */
public interface TurnoService {

    List<TurnoResponse> listar();

    TurnoResponse buscarPorId(long id);

    TurnoResponse buscarPorCodigo(String codigo);

    TurnoResponse crear(TurnoRequest datos);

    TurnoResponse actualizar(long id, TurnoRequest datos);

    /** Solo el administrador puede eliminar. */
    void eliminar(long id, UsuarioAutenticado quien);
}
