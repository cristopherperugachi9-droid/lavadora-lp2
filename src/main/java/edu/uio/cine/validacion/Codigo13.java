package edu.uio.cine.validacion;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Bean Validation: el campo debe ser un código EAN-13 real (ver {@link CodigoUtil}). Vacío lo controla @NotBlank. */
@Documented
@Constraint(validatedBy = Codigo13.Validador.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface Codigo13 {

    String message() default "El código no es válido.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<Codigo13, String> {
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext ctx) {
            if (valor == null || valor.isBlank()) {
                return true;
            }
            String motivo = CodigoUtil.motivoInvalido(valor);
            if (motivo == null) {
                return true;
            }
            ctx.disableDefaultConstraintViolation();
            ctx.buildConstraintViolationWithTemplate(motivo).addConstraintViolation();
            return false;
        }
    }
}
