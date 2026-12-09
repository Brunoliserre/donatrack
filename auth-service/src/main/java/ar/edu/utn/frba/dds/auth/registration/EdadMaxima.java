package ar.edu.utn.frba.dds.auth.registration;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;

/** Rechaza fechas de nacimiento imposibles por antigüedad (por ejemplo, un año 1000). */
@Constraint(validatedBy = EdadMaxima.Validator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface EdadMaxima {
    int value() default 120;

    String message() default "Ingresá una fecha de nacimiento válida: no puede superar los 120 años.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<EdadMaxima, LocalDate> {
        private int maxima;

        @Override
        public void initialize(EdadMaxima annotation) {
            maxima = annotation.value();
        }

        @Override
        public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
            if (value == null) {
                return true;
            }
            LocalDate hoy = LocalDate.now();
            if (value.isAfter(hoy)) {
                return true; // ya lo invalida @PastOrPresent
            }
            // Comparar contra hoy menos N años evita el desborde de value.plusYears(...) con fechas extremas.
            return !value.isBefore(hoy.minusYears(maxima));
        }
    }
}
