package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BibliotecaPromptsTest {

    private BibliotecaPrompts biblioteca;

    @BeforeEach
    void setUp() {
        biblioteca = new BibliotecaPrompts();
    }

    @Test
    void cargaUnPromptDelClasspath() {
        assertEquals("Prompt de prueba\n", biblioteca.cargar("prueba"));
    }

    @Test
    void rechazaNombresConRuta() {
        assertThrows(IllegalArgumentException.class, () -> biblioteca.cargar("../secreto"));
    }

    @Test
    void fallaSiElPromptNoExiste() {
        assertThrows(IllegalStateException.class, () -> biblioteca.cargar("no_existe"));
    }
}
