package com.devsenior.sillon.usuario;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * Contraseña de 8 a 72 caracteres. BCrypt admite 72 bytes, y una tilde o un emoji ocupan más de uno,
 * por eso también se revisa el tamaño en bytes.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordValida.Validador.class)
public @interface PasswordValida {

    String message() default "debe tener entre 8 y 72 caracteres (las tildes y los emojis cuentan más de uno)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<PasswordValida, String> {

        private static final int MINIMO_CARACTERES = 8;
        private static final int MAXIMO_BYTES = 72;

        @Override
        public boolean isValid(String password, ConstraintValidatorContext contexto) {
            return password != null
                    && !password.isBlank()
                    && password.length() >= MINIMO_CARACTERES
                    && password.getBytes(StandardCharsets.UTF_8).length <= MAXIMO_BYTES;
        }
    }
}
