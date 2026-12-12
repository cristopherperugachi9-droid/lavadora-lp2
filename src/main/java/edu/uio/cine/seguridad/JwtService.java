package edu.uio.cine.seguridad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Emite y verifica tokens JWT firmados con HMAC-SHA256 (HS256).
 * Un JWT son tres partes en Base64URL separadas por puntos: cabecera.contenido.firma.
 * La firma se calcula con la clave secreta, así que nadie puede cambiar el contenido sin invalidarla.
 */
@Service
public class JwtService {

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final String CABECERA = B64.encodeToString(
            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] clave;
    private final long minutos;
    private final JsonMapper json = JsonMapper.builder().build();
    /** Tokens cerrados antes de vencer (cierre de sesión o inactividad) → segundo en que vencen. */
    private final Map<String, Long> revocados = new ConcurrentHashMap<>();

    public JwtService(@Value("${cine.jwt.clave}") String clave,
                      @Value("${cine.jwt.minutos:120}") long minutos) {
        if (clave == null || clave.length() < 32) {
            throw new IllegalStateException(
                    "Define la variable de entorno JWT_CLAVE con al menos 32 caracteres (ver .env.example).");
        }
        this.clave = clave.getBytes(StandardCharsets.UTF_8);
        this.minutos = minutos;
    }

    public record TokenEmitido(String token, Instant expira) {
    }

    public TokenEmitido emitir(UsuarioAutenticado u) {
        Instant ahora = Instant.now();
        Instant expira = ahora.plusSeconds(minutos * 60);
        Map<String, Object> contenido = new LinkedHashMap<>();
        contenido.put("sub", u.username());
        contenido.put("uid", u.id());
        contenido.put("nombre", u.nombre());
        contenido.put("rol", u.rol());
        contenido.put("iat", ahora.getEpochSecond());
        contenido.put("exp", expira.getEpochSecond());
        String cuerpo = B64.encodeToString(json.writeValueAsBytes(contenido));
        String firmado = CABECERA + "." + cuerpo;
        return new TokenEmitido(firmado + "." + B64.encodeToString(firmar(firmado)), expira);
    }

    /** Devuelve el usuario si el token es auténtico y no ha vencida; vacío en cualquier otro caso. */
    public Optional<UsuarioAutenticado> verificar(String token) {
        if (token == null) {
            return Optional.empty();
        }
        String[] partes = token.split("\\.");
        if (partes.length != 3 || !CABECERA.equals(partes[0])) {
            return Optional.empty();
        }
        try {
            byte[] firmaRecibida = B64D.decode(partes[2]);
            byte[] firmaCorrecta = firmar(partes[0] + "." + partes[1]);
            if (!MessageDigest.isEqual(firmaRecibida, firmaCorrecta)) {
                return Optional.empty();
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> c = json.readValue(B64D.decode(partes[1]), Map.class);
            long exp = ((Number) c.get("exp")).longValue();
            if (Instant.now().getEpochSecond() >= exp || revocados.containsKey(partes[2])) {
                return Optional.empty();
            }
            return Optional.of(new UsuarioAutenticado(((Number) c.get("uid")).longValue(),
                    (String) c.get("sub"), (String) c.get("nombre"), (String) c.get("rol")));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Revoca un token auténtico hasta su vencimiento (se guarda su firma, que lo identifica).
     * Los ya vencidos se limpian de la lista en cada llamada para que no crezca sin límite.
     */
    public void revocar(String token) {
        if (verificar(token).isEmpty()) {
            return;
        }
        String[] partes = token.split("\\.");
        @SuppressWarnings("unchecked")
        Map<String, Object> c = json.readValue(B64D.decode(partes[1]), Map.class);
        long ahora = Instant.now().getEpochSecond();
        revocados.values().removeIf(exp -> exp <= ahora);
        revocados.put(partes[2], ((Number) c.get("exp")).longValue());
    }

    private byte[] firmar(String datos) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(clave, "HmacSHA256"));
            return mac.doFinal(datos.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo firmar el token", e);
        }
    }
}
