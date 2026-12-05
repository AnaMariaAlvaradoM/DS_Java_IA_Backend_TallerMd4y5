package com.devsenior.sillon.chat.dto;

import com.devsenior.sillon.ia.dto.FacturaIA;

/**
 * Respuesta pública del chatbot con el estado de escalamiento y la factura de IA.
 */
public record RespuestaChat(
        String respuesta,
        boolean escalado,
        Long solicitudId,
        FacturaIA factura
) {
}
