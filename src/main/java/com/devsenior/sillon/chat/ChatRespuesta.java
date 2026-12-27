package com.devsenior.sillon.chat;

import com.devsenior.sillon.ia.Factura;

/** "solicitudId" es null si la conversación no pasó a una persona. */
public record ChatRespuesta(String respuesta, boolean escalado, Long solicitudId, Factura factura) {
}
