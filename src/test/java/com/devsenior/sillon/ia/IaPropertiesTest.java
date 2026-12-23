package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.FacturaIA;
import com.devsenior.sillon.ia.dto.RespuestaIA;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IaPropertiesTest {

    @Test
    @DisplayName("constructor_valoresNoPositivos_asignaValoresPorDefecto")
    void constructor_valoresNoPositivos_asignaValoresPorDefecto() {
        IaProperties props = new IaProperties(0, -5, null, null);

        assertEquals(30, props.timeoutSegundos());
        assertEquals(1024, props.maxTokens());
    }

    @Test
    @DisplayName("calcularCosto_conPreciosConfigurados_retornaCostoExacto")
    void calcularCosto_conPreciosConfigurados_retornaCostoExacto() {
        IaProperties.Proveedor proveedor = new IaProperties.Proveedor(
                "https://ejemplo.test",
                "modelo-test",
                "llave",
                new BigDecimal("0.30"),
                new BigDecimal("2.50")
        );

        BigDecimal costo = proveedor.calcularCosto(1000, 200);

        assertEquals(0, new BigDecimal("0.00080000").compareTo(costo));
    }

    @Test
    @DisplayName("facturaIA_deRespuesta_copiaTodosLosCampos")
    void facturaIA_deRespuesta_copiaTodosLosCampos() {
        RespuestaIA respuesta = new RespuestaIA(
                "ok", "openai", "gemini-2.5-flash-lite", 100, 50, new BigDecimal("0.00015"), 120L
        );

        FacturaIA factura = FacturaIA.de(respuesta);

        assertEquals("openai", factura.proveedor());
        assertEquals("gemini-2.5-flash-lite", factura.modelo());
        assertEquals(100, factura.tokensEntrada());
        assertEquals(50, factura.tokensSalida());
        assertEquals(new BigDecimal("0.00015"), factura.costoEstimado());
        assertEquals(120L, factura.milisegundos());
    }
}
