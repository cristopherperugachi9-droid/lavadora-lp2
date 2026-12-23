package edu.uio.cine.seguridad;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Qué rutas exigen token: sin él responden 401, también si la URL se escribe codificada. */
class JwtFiltroTest {

    private final JwtFiltro filtro = new JwtFiltro(new JwtService("clave-de-prueba-de-al-menos-32-caracteres", 5));

    @ParameterizedTest
    @CsvSource({
            "GET,    /api/v1/turnos,     401",
            "DELETE, /api/v1/turnos/1,   401",
            "GET,    /api/v1/bahias,     401",
            "GET,    /%61pi/v1/turnos,   401",
            "GET,    /api/v1;a/turnos,   401",
            "POST,   /ws/turnos,         401",
            "GET,    /ws/turnos,         200",
            "POST,   /ws/cine,           200",
            "POST,   /api/v1/auth/login, 200"})
    void sinToken(String metodo, String ruta, int esperado) throws Exception {
        MockHttpServletRequest peticion = new MockHttpServletRequest(metodo, ruta);
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(peticion, respuesta, new MockFilterChain());
        assertEquals(esperado, respuesta.getStatus());
    }
}
