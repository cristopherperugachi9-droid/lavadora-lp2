package edu.uio.cine.auth;

import edu.uio.cine.auth.dto.LoginRequest;
import edu.uio.cine.auth.dto.LoginResponse;
import edu.uio.cine.auth.dto.RegistroRequest;
import edu.uio.cine.auth.model.Usuario;
import edu.uio.cine.auth.service.AuthServiceImpl;
import edu.uio.cine.auth.service.CredencialesInvalidasException;
import edu.uio.cine.auth.service.UsuarioServiceImpl;
import edu.uio.cine.seguridad.JwtService;
import edu.uio.cine.seguridad.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Registro → hash BCrypt → inicio de sesión, con el mismo PasswordHasher que usa la aplicación. */
class AuthServiceImplTest {

    private UsuarioServiceImplTest.UsuariosEnMemoria repo;
    private UsuarioServiceImpl usuarios;
    private AuthServiceImpl auth;
    private JwtService jwt;

    @BeforeEach
    void preparar() {
        repo = new UsuarioServiceImplTest.UsuariosEnMemoria();
        PasswordHasher hasher = new PasswordHasher();
        jwt = new JwtService("clave-de-prueba-de-al-menos-32-caracteres", 120);
        usuarios = new UsuarioServiceImpl(repo, hasher);
        auth = new AuthServiceImpl(repo, hasher, jwt);
    }

    @Test
    void elRegistroGuardaBcryptYElLoginFuncionaConEsaClave() {
        usuarios.registrarCuenta(new RegistroRequest("1704567898", "Carla Mora", "cmora", "Cine2026"));
        assertTrue(repo.datos.get(0).passwordHash().startsWith("$2a$12$"));

        LoginResponse ok = auth.iniciarSesion(new LoginRequest("CMora", "Cine2026"));
        assertTrue(jwt.verificar(ok.token()).isPresent());
        assertThrows(CredencialesInvalidasException.class, () -> auth.iniciarSesion(new LoginRequest("cmora", "Otra2026")));
    }

    @Test
    void dosUsuariosConLaMismaClaveTienenSaltsDistintos() {
        usuarios.registrarCuenta(new RegistroRequest("1704567898", "Carla Mora", "cmora", "Cine2026"));
        usuarios.registrarCuenta(new RegistroRequest("0912345675", "Diego Paredes", "dparedes", "Cine2026"));
        String a = repo.datos.get(0).passwordHash();
        String b = repo.datos.get(1).passwordHash();
        assertNotEquals(a.substring(7, 29), b.substring(7, 29));
        auth.iniciarSesion(new LoginRequest("cmora", "Cine2026"));
        auth.iniciarSesion(new LoginRequest("dparedes", "Cine2026"));
    }

    @Test
    void unaCuentaAntiguaEnPbkdf2PasaABcryptAlIniciarSesion() throws Exception {
        byte[] sal = new byte[16];
        byte[] derivada = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec("Antigua2026".toCharArray(), sal, 1000, 256)).getEncoded();
        String antiguo = "pbkdf2_sha256$1000$" + Base64.getEncoder().encodeToString(sal) + "$"
                + Base64.getEncoder().encodeToString(derivada);
        repo.guardar(new Usuario(null, "1704567898", "cmora", "Carla Mora", antiguo, Usuario.TAQUILLERO, true, null));

        auth.iniciarSesion(new LoginRequest("cmora", "Antigua2026"));

        String nuevo = repo.datos.get(0).passwordHash();
        assertTrue(nuevo.startsWith("$2a$12$"));
        assertEquals("cmora", auth.iniciarSesion(new LoginRequest("cmora", "Antigua2026")).username());
    }

    @Test
    void cerrarSesionRevocaElToken() {
        usuarios.registrarCuenta(new RegistroRequest("1704567898", "Carla Mora", "cmora", "Cine2026"));
        String token = auth.iniciarSesion(new LoginRequest("cmora", "Cine2026")).token();
        auth.cerrarSesion(token);
        assertTrue(jwt.verificar(token).isEmpty());
    }
}
