package edu.uio.cine.reserva.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** Nueva reserva: un cliente, la fecha de la función y de 1 a 5 películas con sus boletos (FormArray en el front). */
public record ReservaRequest(
        @NotNull(message = "Elige un cliente.")
        @Positive(message = "Elige un cliente.")
        Long clienteId,

        @NotNull(message = "La fecha de la función es obligatoria.")
        @Future(message = "La fecha de la función debe ser posterior a hoy.")
        LocalDate fechaFuncion,

        @NotEmpty(message = "Agrega al menos una película.")
        @Size(max = 5, message = "Una reserva lleva como máximo 5 películas distintas.")
        List<@Valid Detalle> detalles) {

    public record Detalle(
            @NotNull(message = "Elige una película.")
            @Positive(message = "Elige una película.")
            Long peliculaId,

            @NotNull(message = "Indica la cantidad.")
            @Min(value = 1, message = "La cantidad mínima es 1.")
            @Max(value = 5, message = "La cantidad máxima es 5.")
            Integer cantidad) {
    }
}
