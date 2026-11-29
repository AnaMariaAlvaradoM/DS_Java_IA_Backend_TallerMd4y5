package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.devsenior.sillon.chat.RespuestaChatbotIA;
import com.devsenior.sillon.cita.MensajeRecordatorio;
import com.devsenior.sillon.compartido.RespuestaIAInvalidaException;

import tools.jackson.databind.ObjectMapper;

class LectorJsonIATest {

    private final LectorJsonIA lector = new LectorJsonIA(new ObjectMapper());

    @Test
    void extraeElJsonRodeadoDeTexto() {
        RespuestaIA respuesta = respuesta(
                "Claro, aqui va: {\"respuesta\":\"Buenos dias\",\"escalar\":false} listo.");

        RespuestaChatbotIA chatbot = lector.leer(respuesta, RespuestaChatbotIA.class);

        assertEquals("Buenos dias", chatbot.respuesta());
        assertFalse(chatbot.escalar());
    }

    @Test
    void escalamientoSeLeeComoVerdadero() {
        RespuestaIA respuesta = respuesta(
                "{\"respuesta\":\"Un momento por favor\",\"escalar\":true}");

        RespuestaChatbotIA chatbot = lector.leer(respuesta, RespuestaChatbotIA.class);

        assertTrue(chatbot.escalar());
    }

    @Test
    void textoSinJsonSeRechaza() {
        RespuestaIA respuesta = respuesta("Hola, como puedo ayudarte hoy");

        assertThrows(RespuestaIAInvalidaException.class,
                () -> lector.leer(respuesta, RespuestaChatbotIA.class));
    }

    @Test
    void jsonMalformadoSeRechaza() {
        RespuestaIA respuesta = respuesta("{\"respuesta\": sin comillas}");

        assertThrows(RespuestaIAInvalidaException.class,
                () -> lector.leer(respuesta, RespuestaChatbotIA.class));
    }

    @Test
    void mensajeDeRecordatorioSeLee() {
        RespuestaIA respuesta = respuesta("{\"mensaje\":\"Hola Ana, le recordamos su cita\"}");

        MensajeRecordatorio mensaje = lector.leer(respuesta, MensajeRecordatorio.class);

        assertEquals("Hola Ana, le recordamos su cita", mensaje.mensaje());
    }

    private static RespuestaIA respuesta(String texto) {
        return new RespuestaIA(texto, "gemini", "flash", 100, 30,
                new BigDecimal("0.0001"), 500L);
    }
}
