package edu.uio.cine.seguridad;

import edu.uio.cine.comun.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Optional;

/**
 * Protege /api/v1/**: exige "Authorization: Bearer &lt;token&gt;" válido, salvo en el login.
 * También protege la consulta SOAP de turnos (POST /ws/turnos); su WSDL (GET) es público.
 * El SOAP de la distribuidora (/ws/cine) no pasa por aquí: lo usa el sistema externo, no los usuarios del front.
 */
public class JwtFiltro extends OncePerRequestFilter {

    private static final String RUTA_PROTEGIDA = "/api/v1/";
    private static final String RUTA_LOGIN = "/api/v1/auth/login";
    private static final String RUTA_REGISTRO = "/api/v1/auth/registro";
    private static final String RUTA_SOAP_TURNOS = "/ws/turnos";

    private final JwtService jwtService;
    // Jackson 3 ya trae soporte para fechas de java.time (OffsetDateTime de ApiError).
    private final JsonMapper json = JsonMapper.builder().build();

    public JwtFiltro(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        // Ruta ya decodificada, la misma que usa Spring para elegir el controller. Con getRequestURI() (texto
        // original) bastaba escribir /%61pi/v1/turnos para saltarse el filtro y entrar sin token.
        String ruta = UrlPathHelper.defaultInstance.getPathWithinApplication(req);
        if (ruta.equals(RUTA_SOAP_TURNOS)) {
            return "GET".equals(req.getMethod()) || "OPTIONS".equals(req.getMethod());
        }
        return !ruta.startsWith(RUTA_PROTEGIDA)
                || ruta.equals(RUTA_LOGIN)
                || ruta.equals(RUTA_REGISTRO)
                || "OPTIONS".equalsIgnoreCase(req.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
            throws ServletException, IOException {
        String cabecera = req.getHeader("Authorization");
        String token = cabecera != null && cabecera.startsWith("Bearer ") ? cabecera.substring(7).trim() : null;
        Optional<UsuarioAutenticado> usuario = jwtService.verificar(token);
        if (usuario.isEmpty()) {
            res.setStatus(HttpStatus.UNAUTHORIZED.value());
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            res.setCharacterEncoding("UTF-8");
            String mensaje = token == null ? "Inicia sesión para continuar." : "La sesión venció o no es válida. Vuelve a iniciar sesión.";
            json.writeValue(res.getOutputStream(),
                    ApiError.de(401, "Unauthorized", mensaje, req.getRequestURI(), null));
            return;
        }
        req.setAttribute(UsuarioAutenticado.ATRIBUTO, usuario.get());
        cadena.doFilter(req, res);
    }
}
