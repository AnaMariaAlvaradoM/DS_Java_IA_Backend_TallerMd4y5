package com.devsenior.sillon.chat.dto;

/**
 * Rol del participante en cada turno del historial de conversación.
 */
public enum RolTurno {
    CLIENTE("Cliente"),
    ASISTENTE("Asistente");

    private final String etiqueta;

    RolTurno(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
