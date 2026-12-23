package edu.uio.cine.lavadora.dto;

import edu.uio.cine.lavadora.model.Turno;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** DTO de salida: el turno con el nombre y la tarifa de su bahía, no solo el id. */
public record TurnoResponse(Long id, String codigo, String placa, String clienteNombre, LocalDateTime fechaIngreso,
                            int minutos, String estado, Long bahiaId, String bahiaNombre, BigDecimal bahiaTarifa) {

    public static TurnoResponse de(Turno t) {
        return new TurnoResponse(t.id(), t.codigo(), t.placa(), t.clienteNombre(), t.fechaIngreso(), t.minutos(),
                t.estado().name(), t.bahia().id(), t.bahia().nombre(), t.bahia().tarifa());
    }
}
