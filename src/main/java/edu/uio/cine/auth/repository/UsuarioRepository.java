package edu.uio.cine.auth.repository;

import edu.uio.cine.auth.model.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository {

    Optional<Usuario> buscarPorUsername(String username);

    Optional<Usuario> buscarPorId(long id);

    List<Usuario> listar();

    boolean existeUsername(String username);

    boolean existeCedula(String cedula);

    Usuario guardar(Usuario usuario);

    void cambiarActivo(long id, boolean activo);

    /** Reemplaza el hash guardado (se usa para pasar cuentas antiguas a BCrypt al iniciar sesión). */
    void actualizarHash(long id, String passwordHash);
}
