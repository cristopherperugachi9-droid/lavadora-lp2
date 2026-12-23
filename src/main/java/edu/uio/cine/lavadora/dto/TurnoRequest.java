package edu.uio.cine.lavadora.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * DTO de entrada para crear y editar un turno.
 * El estado llega como texto (no como enum) para que un valor desconocido dé un 400 con el mensaje en su campo.
 */
public record TurnoRequest(
        @NotBlank(message = "El código es obligatorio.")
        @Pattern(regexp = "^LVD-[0-9]{4}$", message = "El código debe tener el formato LVD-0001.")
        String codigo,

        @NotBlank(message = "La placa es obligatoria.")
        @Pattern(regexp = "^[A-Z]{3}-[0-9]{4}$", message = "La placa debe tener el formato AAA-1234.")
        String placa,

        @NotBlank(message = "El nombre del cliente es obligatorio.")
        @Size(min = 2, max = 120, message = "El nombre debe tener entre 2 y 120 caracteres.")
        @Pattern(regexp = "^[\\p{L} .'-]+$", message = "El nombre solo admite letras, espacios, puntos y guiones.")
        String clienteNombre,

        @NotNull(message = "La fecha de ingreso es obligatoria.")
        LocalDateTime fechaIngreso,

        @NotNull(message = "Los minutos son obligatorios.")
        @Min(value = 10, message = "El mínimo es 10 minutos.")
        @Max(value = 240, message = "El máximo es 240 minutos.")
        Integer minutos,

        @NotBlank(message = "El estado es obligatorio.")
        @Pattern(regexp = "^(EN_PROCESO|TERMINADO)$", message = "El estado debe ser EN_PROCESO o TERMINADO.")
        String estado,

        @NotNull(message = "Elige una bahía.")
        @Positive(message = "Elige una bahía.")
        Long bahiaId) {

    /** Se ejecuta antes de validar: quita espacios sobrantes para que " Ana " y "Ana" sean lo mismo. */
    public TurnoRequest {
        codigo = codigo == null ? null : codigo.trim();
        placa = placa == null ? null : placa.trim();
        clienteNombre = clienteNombre == null ? null : clienteNombre.trim().replaceAll("\\s+", " ");
    }
}
