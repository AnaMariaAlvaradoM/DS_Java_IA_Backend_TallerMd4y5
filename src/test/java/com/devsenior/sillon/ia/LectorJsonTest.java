package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.devsenior.sillon.compartido.RespuestaIaInvalidaException;

import tools.jackson.databind.ObjectMapper;

class LectorJsonTest {

    private LectorJson lector;

    @BeforeEach
    void setUp() {
        lector = new LectorJson(new ObjectMapper());
    }

    @Test
    void leeUnJsonValido() {
        assertEquals("Hola", lector.leer("{\"mensaje\":\"Hola\"}").path("mensaje").asString());
    }

    @Test
    void aceptaJsonDentroDeUnBloqueMarkdown() {
        String contenido = """
                ```json
                {"mensaje":"Hola desde el bloque"}
                ```
                """;

        assertEquals("Hola desde el bloque",
                lector.leer(contenido).path("mensaje").asString());
    }

    @Test
    void rechazaJsonInvalidoCon502() {
        RespuestaIaInvalidaException ex = assertThrows(RespuestaIaInvalidaException.class,
                () -> lector.leer("{\"mensaje\":"));

        assertEquals(502, ex.getCodigo());
    }

    @Test
    void rechazaUnArregloQueNoEsObjetoCon502() {
        RespuestaIaInvalidaException ex = assertThrows(RespuestaIaInvalidaException.class,
                () -> lector.leer("[1, 2, 3]"));

        assertEquals(502, ex.getCodigo());
    }

    @Test
    void rechazaContenidoVacioCon502() {
        RespuestaIaInvalidaException ex = assertThrows(RespuestaIaInvalidaException.class,
                () -> lector.leer("   "));

        assertEquals(502, ex.getCodigo());
    }
}
