package com.devsenior.sillon.pago.dto;

/**
 * procesado es false cuando el evento ya se había procesado antes (o no es de un tipo que Sillón use).
 */
public record WebhookRespuesta(boolean recibido, boolean procesado) {
}
