package com.devsenior.sillon.ia.excepcion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProveedorIAExceptionTest {

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404})
    @DisplayName("desdeEstadoHttp_erroresDeConfiguracion_marcaErrorDeConfiguracionTrue")
    void desdeEstadoHttp_erroresDeConfiguracion_marcaErrorDeConfiguracionTrue(int estadoHttp) {
        ProveedorIAException ex = ProveedorIAException.desdeEstadoHttp("openai", estadoHttp);

        assertTrue(ex.isErrorDeConfiguracion());
        assertEquals("openai: respondió HTTP " + estadoHttp, ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 500, 502, 503, 504})
    @DisplayName("desdeEstadoHttp_erroresTemporales_marcaErrorDeConfiguracionFalse")
    void desdeEstadoHttp_erroresTemporales_marcaErrorDeConfiguracionFalse(int estadoHttp) {
        ProveedorIAException ex = ProveedorIAException.desdeEstadoHttp("claude", estadoHttp);

        assertFalse(ex.isErrorDeConfiguracion());
        assertEquals("claude: respondió HTTP " + estadoHttp, ex.getMessage());
    }
}
