package edu.uio.cine.auth.service;

import edu.uio.cine.auth.dto.RegistroRequest;
import edu.uio.cine.auth.dto.UsuarioRequest;
import edu.uio.cine.auth.dto.UsuarioResponse;
import edu.uio.cine.seguridad.UsuarioAutenticado;

import java.util.List;

public interface UsuarioService {

    List<UsuarioResponse> listar(UsuarioAutenticado quien);

    UsuarioResponse registrar(UsuarioRequest datos, UsuarioAutenticado quien);

    /** Registro público desde la pantalla de ingreso: siempre crea un TAQUILLERO activo. */
    UsuarioResponse registrarCuenta(RegistroRequest datos);

    UsuarioResponse cambiarActivo(long id, boolean activo, UsuarioAutenticado quien);
}
