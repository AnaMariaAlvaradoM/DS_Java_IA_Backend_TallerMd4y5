package com.devsenior.sillon.pago.dto;

import com.devsenior.sillon.pago.model.TipoCompra;

/**
 * Respuesta al crear una sesión de pago en Stripe Checkout.
 */
public record RespuestaSesionPago(
        TipoCompra tipo,
        String sesionId,
        String urlPago
) {
}
