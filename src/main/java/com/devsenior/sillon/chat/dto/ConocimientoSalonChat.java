package com.devsenior.sillon.chat.dto;

/**
 * Conocimiento verificado del salón extraído en lectura transaccional para alimentar al chatbot.
 */
public record ConocimientoSalonChat(
        Long salonId,
        String salonNombre,
        String direccion,
        String horario,
        String catalogo
) {
}
