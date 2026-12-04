package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.FacturaIa;

/**
 * Agrupa el contenido textual devuelto por el modelo de IA junto con su factura de consumo.
 */
public record RespuestaIa(
        String contenido,
        FacturaIa factura
) {
}
