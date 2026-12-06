package com.devsenior.sillon.chat.dto;

import com.devsenior.sillon.ia.dto.FacturaIA;

/**
 * solicitudId es null cuando la conversación no se escaló.
 */
public record ChatDTO(
        String respuesta,
        boolean escalado,
        Long solicitudId,
        FacturaIA factura
) {
}
