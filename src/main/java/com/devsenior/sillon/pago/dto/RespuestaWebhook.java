package com.devsenior.sillon.pago.dto;

/**
 * Respuesta devuelta a Stripe tras recibir un webhook.
 */
public record RespuestaWebhook(
        boolean recibido,
        boolean procesado
) {
}
