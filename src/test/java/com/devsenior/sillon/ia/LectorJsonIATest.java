package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

class LectorJsonIATest {

    record Mensaje(String mensaje) {
    }

    private final LectorJsonIA lector = new LectorJsonIA(JsonMapper.builder().build());

    @Test
    void leer_jsonLimpio_devuelveElObjeto() {
        Mensaje leido = lector.leer(respuesta("{\"mensaje\": \"Hola, Andrés\"}"), Mensaje.class);
        assertEquals("Hola, Andrés", leido.mensaje());
    }

    @Test
    void leer_jsonEntreBloquesDeCodigo_loExtrae() {
        Mensaje leido = lector.leer(respuesta("```json\n{\"mensaje\": \"Hola\"}\n```"), Mensaje.class);
        assertEquals("Hola", leido.mensaje());
    }

    @Test
    void leer_textoSinJson_lanzaRespuestaInvalida() {
        assertThrows(RespuestaIAInvalidaException.class,
                () -> lector.leer(respuesta("Claro, aquí está su recordatorio"), Mensaje.class));
    }

    @Test
    void leer_jsonMalFormado_lanzaRespuestaInvalida() {
        assertThrows(RespuestaIAInvalidaException.class,
                () -> lector.leer(respuesta("{\"mensaje\": \"Hola\""), Mensaje.class));
    }

    private RespuestaIA respuesta(String texto) {
        return new RespuestaIA(texto, "openai", "modelo-prueba", 10, 5, BigDecimal.ZERO, 100);
    }
}
