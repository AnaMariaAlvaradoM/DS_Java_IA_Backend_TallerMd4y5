package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

class BibliotecaPromptsTest {

    private final BibliotecaPrompts biblioteca = new BibliotecaPrompts();

    @Test
    void reemplazaTodasLasVariablesDelRecordatorio() {
        String prompt = biblioteca.cargar("recordatorio", Map.of(
                "salon", "Barberia Central",
                "cliente", "Ana",
                "datos", "Corte de 30 minutos"));

        assertTrue(prompt.contains("Barberia Central"));
        assertTrue(prompt.contains("Ana"));
        assertTrue(prompt.contains("Corte de 30 minutos"));
        assertFalse(prompt.contains("{{"));
    }

    @Test
    void variablesFaltantesGeneranError() {
        assertThrows(IllegalStateException.class,
                () -> biblioteca.cargar("chatbot", Map.of("salon", "Barberia Central")));
    }

    @Test
    void promptInexistenteGeneraError() {
        assertThrows(IllegalStateException.class,
                () -> biblioteca.cargar("no-existe", Map.of()));
    }

    @Test
    void promptDelChatbotPideLasClavesDeLaIA() {
        String prompt = biblioteca.cargar("chatbot", Map.of(
                "salon", "Barberia Central",
                "direccion", "Calle 1 # 2-3",
                "horario", "Lunes a sabado de 8:00 a 19:00",
                "catalogo", "Corte - 20000",
                "cliente", "Ana"));

        assertTrue(prompt.contains("\"respuesta\""));
        assertTrue(prompt.contains("\"escalar\""));
        assertFalse(prompt.contains("{{"));
    }
}
