package edu.uio.cine.lavadora.model;

import java.math.BigDecimal;

/** Fila de la tabla bahia: el espacio físico donde se lava el vehículo. */
public record Bahia(Long id, String nombre, BigDecimal tarifa) {
}
