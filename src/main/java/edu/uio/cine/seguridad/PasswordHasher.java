package edu.uio.cine.seguridad;

import edu.uio.cine.comun.ValidacionException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Cifra contraseñas con BCrypt (factor de costo 12).
 * <p>
 * BCrypt genera por sí mismo un salt aleatorio de 16 bytes en cada llamada a {@link #cifrar} y lo guarda
 * dentro del propio hash: {@code $2a$12$<salt de 22 caracteres><hash de 31 caracteres>}. Así cada usuario
 * tiene su salt único, aunque dos personas elijan la misma contraseña, y no hace falta una columna aparte.
 * Para verificar, {@link #coincide} lee el salt y el costo del hash guardado y vuelve a calcularlo.
 * <p>
 * Compatibilidad: las cuentas creadas antes de este cambio tienen un hash PBKDF2
 * ({@code pbkdf2_sha256$iteraciones$sal$hash}). Se siguen aceptando al iniciar sesión y
 * {@link #necesitaActualizar} avisa para volver a guardarlas con BCrypt en ese momento.
 */
@Component
public class PasswordHasher {

    /** Costo 12 = 2^12 rondas: unos cientos de milisegundos por intento, caro para un ataque de fuerza bruta. */
    static final int COSTO = 12;
    /** BCrypt solo usa los primeros 72 bytes de la contraseña: más largo se rechaza para no truncar en silencio. */
    public static final int MAXIMO_BYTES = 72;

    private static final String PBKDF2 = "pbkdf2_sha256";

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(COSTO);

    public String cifrar(String clave) {
        if (clave == null || clave.isEmpty()) {
            throw new ValidacionException("password", "La contraseña es obligatoria.");
        }
        if (clave.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES) {
            throw new ValidacionException("password",
                    "La contraseña es demasiado larga (máximo " + MAXIMO_BYTES + " bytes; las tildes ocupan 2).");
        }
        return bcrypt.encode(clave);
    }

    public boolean coincide(String clave, String guardado) {
        if (clave == null || guardado == null) {
            return false;
        }
        if (guardado.startsWith(PBKDF2 + "$")) {
            return coincidePbkdf2(clave, guardado);
        }
        try {
            return bcrypt.matches(clave, guardado);
        } catch (IllegalArgumentException e) {
            // Contraseña de más de 72 bytes o hash con formato inválido: no coincide.
            return false;
        }
    }

    /** true si el hash no es BCrypt con el costo actual (cuentas antiguas en PBKDF2 o costo menor). */
    public boolean necesitaActualizar(String guardado) {
        return guardado == null || guardado.startsWith(PBKDF2 + "$") || bcrypt.upgradeEncoding(guardado);
    }

    // ---------------------------------------------------------------- formato anterior (solo lectura)

    private static boolean coincidePbkdf2(String clave, String guardado) {
        try {
            String[] partes = guardado.split("\\$", -1);
            if (partes.length != 4) {
                return false;
            }
            int iteraciones = Integer.parseInt(partes[1]);
            if (iteraciones < 1 || iteraciones > 1_000_000) {
                return false;
            }
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, 256);
            try {
                byte[] calculado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
                return MessageDigest.isEqual(esperado, calculado);
            } finally {
                spec.clearPassword();
            }
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            return false;
        }
    }
}
