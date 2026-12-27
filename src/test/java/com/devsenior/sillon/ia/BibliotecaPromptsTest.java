package com.devsenior.sillon.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.UncheckedIOException;
import java.util.Map;

import org.junit.jupiter.api.Test;

class BibliotecaPromptsTest {

    private final BibliotecaPrompts biblioteca = new BibliotecaPrompts();

    @Test
    void reemplazaLasVariablesUnaSolaVez() {
        assertThat(biblioteca.cargar("prueba", Map.of("nombre", "{{salon}} $1", "salon", "La Navaja")).strip())
                .isEqualTo("Hola {{salon}} $1, del salón La Navaja.");
    }

    @Test
    void fallaSiFaltaUnaVariableOElArchivo() {
        assertThatThrownBy(() -> biblioteca.cargar("prueba", Map.of("nombre", "Valentina")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("salon");
        assertThatThrownBy(() -> biblioteca.cargar("no-existe", Map.of())).isInstanceOf(UncheckedIOException.class);
    }
}
