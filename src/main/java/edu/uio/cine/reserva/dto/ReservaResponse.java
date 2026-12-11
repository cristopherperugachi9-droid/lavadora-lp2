package edu.uio.cine.reserva.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReservaResponse(
        Long id,
        Long clienteId,
        String clienteNombre,
        String clienteCedula,
        LocalDate fechaReserva,
        LocalDate fechaFuncion,
        LocalDate fechaCancelacion,
        String estado,
        BigDecimal recargo,
        boolean vencida,
        List<Detalle> detalles) {

    public record Detalle(Long peliculaId, String codigo, String titulo, int cantidad) {
    }
}
