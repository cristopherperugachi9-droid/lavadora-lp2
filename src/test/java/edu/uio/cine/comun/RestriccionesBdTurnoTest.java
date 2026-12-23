package edu.uio.cine.comun;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.sql.SQLException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/** Última barrera: cada restricción de la tabla turno se traduce a un conflicto (409) en su campo. */
class RestriccionesBdTurnoTest {

    @ParameterizedTest
    @CsvSource({
            "23505, uq_turno_codigo,           codigo",
            "23505, uq_turno_bahia_en_proceso, bahiaId",
            "23503, fk_turno_bahia,            bahiaId",
            "23514, ck_turno_placa,            placa",
            "23514, ck_turno_minutos,          minutos",
            "23514, ck_turno_estado,           estado"})
    void restriccionSeTraduceAConflicto(String sqlState, String restriccion, String campo) {
        SQLException error = new SQLException("viola la restricción «" + restriccion + "»", sqlState);
        ConflictoException e = assertInstanceOf(ConflictoException.class, RestriccionesBd.traducir(error));
        assertEquals(Set.of(campo), e.getErrores().keySet());
    }
}
