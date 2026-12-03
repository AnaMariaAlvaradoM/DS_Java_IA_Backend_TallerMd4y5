package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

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
    void reemplazaVariablesDelPrompt() {
        assertEquals("Hola Sara de Barbería\n",
                biblioteca.renderizar("render", Map.of("cliente", "Sara", "salon", "Barbería")));
    }

    @Test
    void elPromptDeRecordatorioPideMensajeYUsaLasVariables() {
        String prompt = biblioteca.cargar("recordatorio");

        assertTrue(prompt.contains("{{salon}}"));
        assertTrue(prompt.contains("{{cliente}}"));
        assertTrue(prompt.contains("{{datos}}"));
        assertTrue(prompt.contains("mensaje"));
        assertTrue(prompt.contains("SÍ"));
    }

    @Test
    void elPromptDeChatbotPideLasClavesYUsaLasCincoVariables() {
        String prompt = biblioteca.cargar("chatbot");

        assertTrue(prompt.contains("{{salon}}"));
        assertTrue(prompt.contains("{{direccion}}"));
        assertTrue(prompt.contains("{{horario}}"));
        assertTrue(prompt.contains("{{catalogo}}"));
        assertTrue(prompt.contains("{{cliente}}"));
        assertTrue(prompt.contains("\"respuesta\""));
        assertTrue(prompt.contains("\"escalar\""));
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
