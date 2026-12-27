package com.devsenior.sillon.pago;

/** "procesado" es false si el evento se repitió o no cambia nada en Sillón. */
public record WebhookRespuesta(boolean recibido, boolean procesado) {
}
