package edu.uio.cine.lavadora.model;

import java.time.LocalDateTime;

/** Fila de la tabla turno, con su bahía ya resuelta (JOIN). El id es null mientras no se guarda. */
public record Turno(Long id, String codigo, String placa, String clienteNombre, LocalDateTime fechaIngreso,
                    int minutos, EstadoTurno estado, Bahia bahia) {
}
