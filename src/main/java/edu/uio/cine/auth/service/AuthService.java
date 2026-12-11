package edu.uio.cine.auth.service;

import edu.uio.cine.auth.dto.LoginRequest;
import edu.uio.cine.auth.dto.LoginResponse;

public interface AuthService {

    /** Verifica usuario y contraseña y emite el token. Lanza CredencialesInvalidasException si no coinciden. */
    LoginResponse iniciarSesion(LoginRequest datos);

    /** Crea el administrador inicial si todavía no existe. */
    void asegurarAdministrador(String username, String clave, String cedula);
}
