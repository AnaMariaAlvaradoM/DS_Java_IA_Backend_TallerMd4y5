package com.devsenior.sillon.pago.dto;

/**
 * Respuesta informativa de la redirección tras finalizar o cancelar un pago en Stripe.
 */
public record ResultadoPagoResponse(
        String estado,
        String mensaje
) {
}
