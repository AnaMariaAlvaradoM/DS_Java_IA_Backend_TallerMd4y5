package com.devsenior.sillon.ia;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ProveedorIAExceptionTest {

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404})
    void debeClasificarErroresDeConfiguracion(
            int estadoHttp) {

        ProveedorIAException excepcion =
                ProveedorIAException.desdeEstadoHttp(
                        "openai",
                        estadoHttp
                );

        assertTrue(
                excepcion.isErrorDeConfiguracion()
        );

        assertEquals(
                "openai: respondió HTTP " + estadoHttp,
                excepcion.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {
            408, 429, 500, 502, 503, 504
    })
    void debeClasificarErroresTemporales(
            int estadoHttp) {

        ProveedorIAException excepcion =
                ProveedorIAException.desdeEstadoHttp(
                        "openai",
                        estadoHttp
                );

        assertFalse(
                excepcion.isErrorDeConfiguracion()
        );

        assertEquals(
                "openai: respondió HTTP " + estadoHttp,
                excepcion.getMessage()
        );
    }
}