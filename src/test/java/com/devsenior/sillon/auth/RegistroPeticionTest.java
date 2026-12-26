package com.devsenior.sillon.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class RegistroPeticionTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void abrir() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    @Test
    void elCorreoQuedaEnMinusculasYSinEspacios() {
        RegistroPeticion peticion = peticion("  Camilo@Navaja.CO ", "secreta123");

        assertThat(peticion.email()).isEqualTo("camilo@navaja.co");
        assertThat(camposConError(peticion)).isEmpty();
    }

    @Test
    void rechazaCorreoYPasswordInvalidos() {
        assertThat(camposConError(peticion("sin-arroba", "corta"))).containsExactly("email", "password");
        assertThat(camposConError(peticion(null, null))).containsExactly("email", "password");
    }

    @Test
    void lasPasswordsSeMidenEnBytesComoLoHaceBCrypt() {
        assertThat(camposConError(peticion("camilo@navaja.co", "a".repeat(72)))).isEmpty();
        assertThat(camposConError(peticion("camilo@navaja.co", "a".repeat(73)))).containsExactly("password");
        // 40 letras con tilde son 80 bytes
        assertThat(camposConError(peticion("camilo@navaja.co", "á".repeat(40)))).containsExactly("password");
    }

    private static List<String> camposConError(RegistroPeticion peticion) {
        return validador.validate(peticion).stream()
                .map(error -> error.getPropertyPath().toString())
                .distinct()
                .sorted()
                .toList();
    }

    private static RegistroPeticion peticion(String email, String password) {
        return new RegistroPeticion("Barbería La Navaja", "Medellín", "Calle 10 # 43-20", "604 555 1234",
                "Camilo Ríos", email, password);
    }
}
