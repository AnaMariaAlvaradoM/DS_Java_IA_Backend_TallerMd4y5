package com.devsenior.sillon.ia;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class LectorJsonIATest {

    private LectorJsonIA lectorJsonIA;

    record MensajePrueba(String mensaje) {
    }

    @BeforeEach
    void setUp() {

        lectorJsonIA = new LectorJsonIA(
                new ObjectMapper()
        );
    }

    @Test
    void debeLeerJsonValido() {

        RespuestaIA respuesta = crearRespuesta(
                "{\"mensaje\":\"Hola\"}"
        );

        MensajePrueba resultado = lectorJsonIA.leer(
                respuesta,
                MensajePrueba.class
        );

        assertEquals("Hola", resultado.mensaje());
    }

    @Test
    void debeLeerJsonDentroDeMarkdown() {

        RespuestaIA respuesta = crearRespuesta("""
                ```json
                {"mensaje":"Hola"}
                ```
                """);

        MensajePrueba resultado = lectorJsonIA.leer(
                respuesta,
                MensajePrueba.class
        );

        assertEquals("Hola", resultado.mensaje());
    }

    @Test
    void debeRechazarTextoSinJson() {

        RespuestaIA respuesta = crearRespuesta(
                "Esta respuesta no contiene JSON"
        );

        assertThrows(
                RespuestaIAInvalidaException.class,
                () -> lectorJsonIA.leer(
                        respuesta,
                        MensajePrueba.class
                )
        );
    }

    @Test
    void debeRechazarJsonMalFormado() {

        RespuestaIA respuesta = crearRespuesta(
                "{\"mensaje\":}"
        );

        assertThrows(
                RespuestaIAInvalidaException.class,
                () -> lectorJsonIA.leer(
                        respuesta,
                        MensajePrueba.class
                )
        );
    }

    @Test
    void debeRechazarRespuestaVacia() {

        RespuestaIA respuesta = crearRespuesta("");

        assertThrows(
                RespuestaIAInvalidaException.class,
                () -> lectorJsonIA.leer(
                        respuesta,
                        MensajePrueba.class
                )
        );
    }

    @Test
    void debeRechazarRespuestaNula() {

        RespuestaIA respuesta = crearRespuesta(null);

        assertThrows(
                RespuestaIAInvalidaException.class,
                () -> lectorJsonIA.leer(
                        respuesta,
                        MensajePrueba.class
                )
        );
    }

    @Test
    void noDebeExponerTextoRecibidoEnLaExcepcion() {

        String textoPrivado = "Información privada del cliente";

        RespuestaIA respuesta = crearRespuesta(textoPrivado);

        RespuestaIAInvalidaException excepcion = assertThrows(
                RespuestaIAInvalidaException.class,
                () -> lectorJsonIA.leer(
                        respuesta,
                        MensajePrueba.class
                )
        );

        assertFalse(
                excepcion.getMessage().contains(textoPrivado)
        );
    }

    private RespuestaIA crearRespuesta(String texto) {

        return new RespuestaIA(
                texto,
                "openai",
                "modelo-prueba",
                100,
                50,
                new BigDecimal("0.000100"),
                200
        );
    }
}