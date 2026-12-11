package edu.uio.cine.pelicula;

import edu.uio.cine.pelicula.dto.PeliculaRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Segunda barrera: las anotaciones de Bean Validation del DTO (las mismas para REST y SOAP). */
class PeliculaRequestValidacionTest {

    private static ValidatorFactory fabrica;
    private static Validator validator;

    @BeforeAll
    static void preparar() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validator = fabrica.getValidator();
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    @Test
    void peliculaCorrectoNoTieneErrores() {
        PeliculaRequest ok = new PeliculaRequest("9780307474728", "El laberinto del fauno", 1L, 1967, "DRAMA",
                new BigDecimal("18.90"), 5);
        assertTrue(validator.validate(ok).isEmpty());
    }

    @Test
    void cadaCampoInvalidoSeReportaConSuNombre() {
        PeliculaRequest malo = new PeliculaRequest("9780307474720", "X", null, 1200, "COMIC", new BigDecimal("-1"), 5000);
        Set<String> campos = validator.validate(malo).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString).collect(Collectors.toSet());
        assertEquals(Set.of("codigo", "titulo", "directorId", "anioEstreno", "genero", "precioEntrada",
                "boletosTotal"), campos);
    }

    @Test
    void precioConTresDecimalesNoPasa() {
        PeliculaRequest malo = new PeliculaRequest("9780307474728", "Título", 1L, 1967, "DRAMA", new BigDecimal("1.999"), 1);
        assertEquals("precioEntrada",
                validator.validate(malo).iterator().next().getPropertyPath().toString());
    }
}
