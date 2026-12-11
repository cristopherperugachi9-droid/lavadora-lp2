package edu.uio.cine.pelicula.dto;

import edu.uio.cine.validacion.Codigo13;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Datos para crear o editar una película. Las mismas reglas se aplican a lo que llega
 * por REST (con @Valid) y por SOAP (el endpoint llama al Validator con este DTO).
 */
public record PeliculaRequest(
        @NotBlank(message = "El código es obligatorio.")
        @Codigo13
        String codigo,

        @NotBlank(message = "El título es obligatorio.")
        @Size(min = 2, max = 200, message = "El título debe tener entre 2 y 200 caracteres.")
        String titulo,

        @NotNull(message = "Elige un director.")
        @Positive(message = "Elige un director.")
        Long directorId,

        @NotNull(message = "El año de estreno es obligatorio.")
        @Min(value = 1888, message = "El año no puede ser anterior a 1888 (primera película filmada).")
        @Max(value = 2100, message = "El año no es válido.")
        Integer anioEstreno,

        @NotBlank(message = "Elige un género.")
        @Pattern(regexp = "DRAMA|COMEDIA|ROMANCE|DOCUMENTAL|ACCION|CIENCIA_FICCION|ANIMACION|TERROR",
                message = "El género no está en la cartelera.")
        String genero,

        @NotNull(message = "El precio de la entrada es obligatorio.")
        @DecimalMin(value = "0.00", message = "El precio no puede ser negativo.")
        @DecimalMax(value = "9999.99", message = "El precio no puede superar 9999,99.")
        @Digits(integer = 4, fraction = 2, message = "El precio admite como máximo 2 decimales.")
        BigDecimal precioEntrada,

        @NotNull(message = "Indica cuántos boletos hay.")
        @Min(value = 0, message = "Los boletos no pueden ser negativos.")
        @Max(value = 1000, message = "Como máximo 1000 boletos.")
        Integer boletosTotal) {
}
