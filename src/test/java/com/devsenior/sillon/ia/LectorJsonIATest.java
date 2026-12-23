package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.RespuestaIaInvalidaException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LectorJsonIATest {

    private LectorJsonIA lectorJsonIA;

    record ObjetoPrueba(String nombre, int valor) {
    }

    @BeforeEach
    void setUp() {
        lectorJsonIA = new LectorJsonIA(new ObjectMapper());
    }

    @Test
    @DisplayName("leer_jsonValidoDirecto_convierteCorrectamente")
    void leer_jsonValidoDirecto_convierteCorrectamente() {
        RespuestaIA respuesta = new RespuestaIA(
                "{\"nombre\": \"corte\", \"valor\": 10}",
                "openai", "gemini", 10, 5, BigDecimal.ZERO, 50L
        );

        ObjetoPrueba resultado = lectorJsonIA.leer(respuesta, ObjetoPrueba.class);

        assertNotNull(resultado);
        assertEquals("corte", resultado.nombre());
        assertEquals(10, resultado.valor());
    }

    @Test
    @DisplayName("leer_jsonConTextoAlrededor_extraeBloqueJsonYConvierte")
    void leer_jsonConTextoAlrededor_extraeBloqueJsonYConvierte() {
        RespuestaIA respuesta = new RespuestaIA(
                "Aquí tienes la respuesta:\n```json\n{\"nombre\": \"tinte\", \"valor\": 25}\n```\nSaludos.",
                "openai", "gemini", 15, 10, BigDecimal.ZERO, 60L
        );

        ObjetoPrueba resultado = lectorJsonIA.leer(respuesta, ObjetoPrueba.class);

        assertNotNull(resultado);
        assertEquals("tinte", resultado.nombre());
        assertEquals(25, resultado.valor());
    }

    @Test
    @DisplayName("leer_sinBloqueJson_lanzaRespuestaIaInvalidaException")
    void leer_sinBloqueJson_lanzaRespuestaIaInvalidaException() {
        RespuestaIA respuesta = new RespuestaIA(
                "No hay llaves aquí",
                "openai", "gemini", 10, 5, BigDecimal.ZERO, 50L
        );

        assertThrows(
                RespuestaIaInvalidaException.class,
                () -> lectorJsonIA.leer(respuesta, ObjetoPrueba.class)
        );
    }

    @Test
    @DisplayName("leer_jsonInvalidoOMalformado_lanzaRespuestaIaInvalidaException")
    void leer_jsonInvalidoOMalformado_lanzaRespuestaIaInvalidaException() {
        RespuestaIA respuesta = new RespuestaIA(
                "{nombre: \"roto\", valor",
                "openai", "gemini", 10, 5, BigDecimal.ZERO, 50L
        );

        assertThrows(
                RespuestaIaInvalidaException.class,
                () -> lectorJsonIA.leer(respuesta, ObjetoPrueba.class)
        );
    }
}
