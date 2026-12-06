package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

class BibliotecaPromptsTest {

    private final BibliotecaPrompts biblioteca = new BibliotecaPrompts();

    @Test
    void cargar_recordatorio_reemplazaLasVariablesYPideLaClaveMensaje() {
        String prompt = biblioteca.cargar("recordatorio", Map.of(
                "salon", "Barbería La Navaja", "cliente", "Andrés Gómez", "datos", "Hora: 10:30 a. m."));

        assertTrue(prompt.contains("Andrés Gómez"));
        assertTrue(prompt.contains("Hora: 10:30 a. m."));
        assertTrue(prompt.contains("\"mensaje\""));
        assertFalse(prompt.contains("{{"));
    }

    @Test
    void cargar_chatbot_pideLasClavesRespuestaYEscalar() {
        String prompt = biblioteca.cargar("chatbot", Map.of(
                "salon", "Barbería La Navaja", "direccion", "Calle 10 # 43-20, Medellín",
                "horario", "Lunes a sábado", "catalogo", "- Corte clásico: 45 minutos, $35.000", "cliente", "Juliana"));

        assertTrue(prompt.contains("\"respuesta\""));
        assertTrue(prompt.contains("\"escalar\""));
        assertTrue(prompt.contains("Corte clásico"));
    }

    @Test
    void cargar_variableSinReemplazar_lanzaError() {
        assertThrows(IllegalStateException.class, () -> biblioteca.cargar("recordatorio", Map.of("salon", "X")));
    }

    @Test
    void cargar_promptInexistente_lanzaError() {
        assertThrows(IllegalStateException.class, () -> biblioteca.cargar("no-existe"));
    }
}
