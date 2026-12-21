package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BibliotecaPromptsTest {

    private BibliotecaPrompts bibliotecaPrompts;

    @BeforeEach
    void setUp() {
        bibliotecaPrompts = new BibliotecaPrompts();
    }

    @Test
    void cargaPlantillaYReemplazaVariablesConFormatoDobleLlave() {
        String resultado = bibliotecaPrompts.cargar("prueba-variables", Map.of(
                "salon", "Barbería La Navaja",
                "cliente", "Laura Gómez"
        ));

        assertTrue(resultado.contains("Barbería La Navaja"));
        assertTrue(resultado.contains("Laura Gómez"));
        assertTrue(resultado.contains("{\"mensaje\": \"texto\"}"));
        assertFalse(resultado.contains("{{"));
    }

    @Test
    void reemplazaPorVacioCuandoVariableEsNula() {
        Map<String, String> variables = new java.util.HashMap<>();
        variables.put("salon", "Barbería Central");
        variables.put("cliente", null);

        String resultado = bibliotecaPrompts.cargar("prueba-variables", variables);

        assertEquals("Eres el asistente de Barbería Central.\nResponde al cliente  con JSON {\"mensaje\": \"texto\"}.", resultado);
    }

    @Test
    void lanzaExcepcionSiPlantillaNoExiste() {
        assertThrows(IllegalStateException.class, () -> bibliotecaPrompts.cargar("inexistente"));
    }

    @Test
    void lanzaExcepcionSiFaltanVariablesPorReemplazar() {
        assertThrows(
                IllegalStateException.class,
                () -> bibliotecaPrompts.cargar("prueba-variables", Map.of("salon", "Barbería La Navaja"))
        );
    }

    @Test
    void cargaPromptsRealesDeRecordatorioYChatbotSinVariablesPendientes() {
        String recordatorio = bibliotecaPrompts.cargar("recordatorio", Map.of(
                "salon", "Barbería La Navaja",
                "cliente", "Carlos Pérez",
                "datos", "Servicio: Corte clásico (45 minutos)"
        ));
        assertTrue(recordatorio.contains("Barbería La Navaja"));
        assertTrue(recordatorio.contains("Carlos Pérez"));
        assertFalse(recordatorio.contains("{{"));

        String chatbot = bibliotecaPrompts.cargar("chatbot", Map.of(
                "salon", "Barbería La Navaja",
                "direccion", "Calle 10 # 43-20, Medellín",
                "horario", "Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.",
                "catalogo", "- Corte clásico (45 minutos): $35000",
                "cliente", "Laura Gómez"
        ));
        assertTrue(chatbot.contains("Barbería La Navaja"));
        assertTrue(chatbot.contains("Laura Gómez"));
        assertFalse(chatbot.contains("{{"));
    }
}
