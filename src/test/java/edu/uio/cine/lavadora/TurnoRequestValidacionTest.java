package edu.uio.cine.lavadora;

import edu.uio.cine.lavadora.dto.TurnoRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Bean Validation del DTO de entrada: cada campo inválido se reporta con su nombre. */
class TurnoRequestValidacionTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 23, 9, 0);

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

    private static Set<String> camposInvalidos(TurnoRequest datos) {
        return validator.validate(datos).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    void turnoCorrectoNoTieneErroresYSeQuitanEspacios() {
        TurnoRequest datos = new TurnoRequest(" LVD-0001 ", "PBA-1234", "  Ana   Paz ", FECHA, 10, "EN_PROCESO", 1L);
        assertEquals(Set.of(), camposInvalidos(datos));
        assertEquals("Ana Paz", datos.clienteNombre());
    }

    @Test
    void todosLosCamposSonObligatorios() {
        assertEquals(Set.of("codigo", "placa", "clienteNombre", "fechaIngreso", "minutos", "estado", "bahiaId"),
                camposInvalidos(new TurnoRequest(null, null, null, null, null, null, null)));
    }

    @ParameterizedTest
    @CsvSource({
            "LVD-1,    PBA-1234, 30,  TERMINADO, codigo",
            "ABC-0001, PBA-1234, 30,  TERMINADO, codigo",
            "LVD-0001, PBA1234,  30,  TERMINADO, placa",
            "LVD-0001, pba-1234, 30,  TERMINADO, placa",
            "LVD-0001, PBA-123,  30,  TERMINADO, placa",
            "LVD-0001, PBA-1234, 9,   TERMINADO, minutos",
            "LVD-0001, PBA-1234, 241, TERMINADO, minutos",
            "LVD-0001, PBA-1234, 30,  ANULADO,   estado"})
    void cadaFormatoIncorrectoSeReportaEnSuCampo(String codigo, String placa, int minutos, String estado, String campo) {
        assertEquals(Set.of(campo),
                camposInvalidos(new TurnoRequest(codigo, placa, "Ana Paz", FECHA, minutos, estado, 1L)));
    }
}
