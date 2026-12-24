package com.devsenior.sillon.pago.dto;

/**
 * Respuesta del endpoint receptor de webhooks de Stripe.
 */
public record WebhookResponse(
        boolean recibido,
        boolean procesado
) {
}
