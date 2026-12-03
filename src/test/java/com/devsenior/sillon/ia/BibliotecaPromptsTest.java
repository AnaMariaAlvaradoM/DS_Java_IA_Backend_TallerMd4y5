package com.devsenior.sillon.ia;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BibliotecaPromptsTest {

    private BibliotecaPrompts bibliotecaPrompts;

    @BeforeEach
    void setUp() {
        bibliotecaPrompts = new BibliotecaPrompts();
    }

    @Test
    @DisplayName("cargar_nombreExistenteSinVariables_retornaContenidoPrompt")
    void cargar_nombreExistenteSinVariables_retornaContenidoPrompt() {
        String prompt = bibliotecaPrompts.cargar("simple");

        assertNotNull(prompt);
        assertTrue(prompt.contains("asistente virtual"));
        assertFalse(prompt.contains("{{"));
    }

    @Test
    @DisplayName("cargar_nombreExistenteConVariables_reemplazaVariablesExitosamente")
    void cargar_nombreExistenteConVariables_reemplazaVariablesExitosamente() {
        Map<String, String> variables = Map.of(
                "salon", "Sillón Studio",
                "catalogo", "Corte $30000"
        );

        String prompt = bibliotecaPrompts.cargar("con-variables", variables);

        assertNotNull(prompt);
        assertTrue(prompt.contains("Salón: Sillón Studio"));
        assertTrue(prompt.contains("Catálogo: Corte $30000"));
        assertFalse(prompt.contains("{{"));
    }

    @Test
    @DisplayName("cargar_promptInexistente_lanzaIllegalStateException")
    void cargar_promptInexistente_lanzaIllegalStateException() {
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> bibliotecaPrompts.cargar("no-existe")
        );

        assertTrue(exception.getMessage().contains("No existe el prompt 'no-existe'"));
    }

    @Test
    @DisplayName("cargar_variablesIncompletas_lanzaIllegalStateException")
    void cargar_variablesIncompletas_lanzaIllegalStateException() {
        Map<String, String> variables = Map.of("salon", "Sillón Studio");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> bibliotecaPrompts.cargar("con-variables", variables)
        );

        assertTrue(exception.getMessage().contains("tiene variables sin reemplazar"));
    }
}
