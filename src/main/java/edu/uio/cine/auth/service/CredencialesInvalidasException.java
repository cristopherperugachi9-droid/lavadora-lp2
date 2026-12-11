package edu.uio.cine.auth.service;

/** Usuario o contraseña incorrectos (401). No se dice cuál de los dos falló. */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException() {
        super("Usuario o contraseña incorrectos.");
    }
}
