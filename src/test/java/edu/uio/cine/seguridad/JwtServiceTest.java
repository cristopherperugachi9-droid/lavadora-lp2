package edu.uio.cine.seguridad;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private final JwtService jwt = new JwtService("clave-de-prueba-de-al-menos-32-caracteres", 120);
    private final UsuarioAutenticado ana = new UsuarioAutenticado(2, "ana", "Ana", "TAQUILLERO");

    @Test
    void unTokenRevocadoAlCerrarSesionYaNoSirve() {
        String token = jwt.emitir(ana).token();
        assertTrue(jwt.verificar(token).isPresent());

        jwt.revocar(token);

        assertTrue(jwt.verificar(token).isEmpty());
        // Otro token del mismo usuario (otra sesión) sigue valiendo.
        assertTrue(jwt.verificar(jwt.emitir(new UsuarioAutenticado(3, "luis", "Luis", "ADMIN")).token()).isPresent());
    }
}
