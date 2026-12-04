package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.devsenior.sillon.compartido.excepcion.PasarelaException;
import com.devsenior.sillon.ia.dto.FacturaIa;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class LectorJsonIaTest {

    private LectorJsonIa lectorJsonIa;

    @BeforeEach
    void setUp() {
        lectorJsonIa = new LectorJsonIa(new ObjectMapper());
    }

    record RespuestaChatbotPrueba(String respuesta, boolean escalar) {
    }

    @Test
    void leeJsonLimpioConClavesObligatorias() {
        RespuestaIa respuestaIa = respuestaDe("{\"respuesta\": \"El corte cuesta 35000\", \"escalar\": false}");

        RespuestaChatbotPrueba resultado = lectorJsonIa.leer(
                respuestaIa,
                RespuestaChatbotPrueba.class,
                "respuesta",
                "escalar"
        );

        assertNotNull(resultado);
        assertEquals("El corte cuesta 35000", resultado.respuesta());
        assertFalse(resultado.escalar());
    }

    @Test
    void limpiaBloqueMarkdownYTextoAlrededorAntesDeParsear() {
        String contenido = "Claro, aquí tienes el resultado:\n```json\n{\"respuesta\": \"Te comunico con un asesor\", \"escalar\": true}\n```\nGracias.";
        RespuestaIa respuestaIa = respuestaDe(contenido);

        JsonNode nodo = lectorJsonIa.leerObjeto(respuestaIa, "respuesta", "escalar");

        assertEquals("Te comunico con un asesor", nodo.get("respuesta").asString());
        assertTrue(nodo.get("escalar").asBoolean());
    }

    @Test
    void lanza502SiRespuestaEsVaciaONoContieneJson() {
        assertThrows(PasarelaException.class, () -> lectorJsonIa.leerObjeto((RespuestaIa) null, "mensaje"));
        assertThrows(PasarelaException.class, () -> lectorJsonIa.leerObjeto(respuestaDe("Texto sin JSON"), "mensaje"));
    }

    @Test
    void lanza502SiJsonEstaMalformado() {
        RespuestaIa respuestaIa = respuestaDe("{\"mensaje\": \"Incompleto\", }");

        assertThrows(PasarelaException.class, () -> lectorJsonIa.leerObjeto(respuestaIa, "mensaje"));
    }

    @Test
    void lanza502SiFaltaClaveObligatoriaOEsNula() {
        RespuestaIa sinClave = respuestaDe("{\"otro\": \"valor\"}");
        RespuestaIa claveNula = respuestaDe("{\"mensaje\": null}");

        assertThrows(PasarelaException.class, () -> lectorJsonIa.leerObjeto(sinClave, "mensaje"));
        assertThrows(PasarelaException.class, () -> lectorJsonIa.leerObjeto(claveNula, "mensaje"));
    }

    private RespuestaIa respuestaDe(String contenido) {
        return new RespuestaIa(
                contenido,
                new FacturaIa("openai", "gemini-2.5-flash", 20, 10, BigDecimal.ZERO, 120)
        );
    }
}
