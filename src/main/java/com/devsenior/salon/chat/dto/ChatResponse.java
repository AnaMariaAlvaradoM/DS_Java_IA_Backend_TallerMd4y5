package com.devsenior.salon.chat.dto;

import com.devsenior.salon.ia.model.FacturaIa;

public record ChatResponse(
        String respuesta,
        boolean escalado,
        Long solicitudId,
        FacturaIa factura
) {
}