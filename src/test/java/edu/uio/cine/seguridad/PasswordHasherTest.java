package edu.uio.cine.seguridad;

import edu.uio.cine.comun.ValidacionException;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void guardaUnHashBcryptYNuncaLaClaveEnTextoPlano() {
        String hash = hasher.cifrar("Cine2026");
        assertTrue(hash.matches("^\\$2[aby]\\$12\\$[./A-Za-z0-9]{53}$"), hash);
        assertFalse(hash.contains("Cine2026"));
    }

    @Test
    void verificaLaClaveCorrectaYRechazaLaIncorrecta() {
        String hash = hasher.cifrar("Cine2026");
        assertTrue(hasher.coincide("Cine2026", hash));
        assertFalse(hasher.coincide("cine2026", hash));
        assertFalse(hasher.coincide("", hash));
        assertFalse(hasher.coincide("Cine2026", null));
    }

    @Test
    void cadaHashTieneSuPropioSaltAunqueLaClaveSeaLaMisma() {
        String a = hasher.cifrar("Cine2026");
        String b = hasher.cifrar("Cine2026");
        // $2a$12$ + 22 caracteres de salt + 31 de hash.
        String saltA = a.substring(7, 29);
        String saltB = b.substring(7, 29);
        assertNotEquals(saltA, saltB);
        assertNotEquals(a, b);
        assertTrue(hasher.coincide("Cine2026", a));
        assertTrue(hasher.coincide("Cine2026", b));
    }

    @Test
    void rechazaClavesDeMasDe72Bytes() {
        assertThrows(ValidacionException.class, () -> hasher.cifrar("a1".repeat(37)));
        assertEquals(60, hasher.cifrar("a1".repeat(36)).length());
    }

    @Test
    void aceptaLasCuentasAntiguasEnPbkdf2YPideActualizarlas() throws Exception {
        byte[] sal = new byte[16];
        byte[] derivada = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec("Antigua2026".toCharArray(), sal, 1000, 256)).getEncoded();
        String antiguo = "pbkdf2_sha256$1000$" + Base64.getEncoder().encodeToString(sal) + "$"
                + Base64.getEncoder().encodeToString(derivada);

        assertTrue(hasher.coincide("Antigua2026", antiguo));
        assertFalse(hasher.coincide("Otra2026", antiguo));
        assertTrue(hasher.necesitaActualizar(antiguo));
        assertFalse(hasher.necesitaActualizar(hasher.cifrar("Antigua2026")));
    }
}
