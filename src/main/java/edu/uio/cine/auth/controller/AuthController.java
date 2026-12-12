package edu.uio.cine.auth.controller;

import edu.uio.cine.auth.dto.LoginRequest;
import edu.uio.cine.auth.dto.LoginResponse;
import edu.uio.cine.auth.dto.RegistroRequest;
import edu.uio.cine.auth.dto.UsuarioResponse;
import edu.uio.cine.auth.service.UsuarioService;
import edu.uio.cine.auth.service.AuthService;
import edu.uio.cine.auth.service.CredencialesInvalidasException;
import edu.uio.cine.comun.ApiError;
import edu.uio.cine.seguridad.UsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UsuarioService usuarioService;

    public AuthController(AuthService authService, UsuarioService usuarioService) {
        this.authService = authService;
        this.usuarioService = usuarioService;
    }

    /** Público: crea una cuenta de TAQUILLERO desde la pantalla de ingreso (cédula validada con @Cedula). */
    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> registro(@Valid @RequestBody RegistroRequest datos) {
        UsuarioResponse creado = usuarioService.registrarCuenta(datos);
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + creado.id())).body(creado);
    }

    /** Público: recibe usuario y contraseña y devuelve el JWT. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest datos) {
        return authService.iniciarSesion(datos);
    }

    /**
     * Protegido: cierra la sesión en el servidor (el token queda revocado aunque no haya vencido).
     * El front lo llama al salir con el botón o al cerrar la sesión por inactividad. 204 sin cuerpo.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String cabecera) {
        authService.cerrarSesion(cabecera.substring("Bearer ".length()).trim());
        return ResponseEntity.noContent().build();
    }

    /** Protegido: devuelve quién es el dueño del token (el front lo usa al recargar la página). */
    @GetMapping("/yo")
    public UsuarioAutenticado yo(@RequestAttribute(UsuarioAutenticado.ATRIBUTO) UsuarioAutenticado usuario) {
        return usuario;
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ApiError> credenciales(CredencialesInvalidasException e, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiError.de(401, "Unauthorized", e.getMessage(), req.getRequestURI(), null));
    }
}
