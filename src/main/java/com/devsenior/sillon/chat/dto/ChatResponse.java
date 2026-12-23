package com.devsenior.sillon.chat.dto;

import com.devsenior.sillon.ia.dto.FacturaIa;

/**
 * Respuesta pública del chatbot con el indicador de escalamiento y la factura de IA.
 */
public record ChatResponse(
        String respuesta,
        boolean escalado,
        Long solicitudId,
        FacturaIa factura
) {
}
