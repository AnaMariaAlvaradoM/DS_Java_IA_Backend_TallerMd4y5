package com.salonia.dto.response;

public record WebhookResponse(
        boolean recibido,
        boolean procesado
) {
}
