package edu.uio.cine.lavadora.dto;

import edu.uio.cine.lavadora.model.Bahia;

import java.math.BigDecimal;

/** DTO de salida para el select del formulario. */
public record BahiaResponse(Long id, String nombre, BigDecimal tarifa) {

    public static BahiaResponse de(Bahia b) {
        return new BahiaResponse(b.id(), b.nombre(), b.tarifa());
    }
}
