package com.devsenior.sillon.pago.dto;

import com.devsenior.sillon.pago.TipoCompra;

/**
 * Respuesta con los datos de la sesión de Stripe Checkout creada.
 */
public record SesionPagoResponse(
        TipoCompra tipo,
        String sesionId,
        String urlPago
) {
}
