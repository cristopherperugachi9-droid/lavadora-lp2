package edu.uio.cine.reserva.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecargoTest {

    private static final LocalDate FUNCION = LocalDate.of(2026, 3, 10);

    @Test
    void conAnticipacionNoHayRecargo() {
        assertEquals(new BigDecimal("0.00"), ReservaServiceImpl.calcularRecargo(FUNCION, FUNCION.minusDays(2)));
        assertEquals(new BigDecimal("0.00"), ReservaServiceImpl.calcularRecargo(FUNCION, FUNCION.minusDays(10)));
    }

    @Test
    void elDiaAnteriorCuestaUnDolar() {
        assertEquals(new BigDecimal("1.00"), ReservaServiceImpl.calcularRecargo(FUNCION, FUNCION.minusDays(1)));
    }

    @Test
    void elMismoDiaODespuesCuestaDosCincuenta() {
        assertEquals(new BigDecimal("2.50"), ReservaServiceImpl.calcularRecargo(FUNCION, FUNCION));
        assertEquals(new BigDecimal("2.50"), ReservaServiceImpl.calcularRecargo(FUNCION, FUNCION.plusDays(3)));
    }
}
