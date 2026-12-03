package com.devsenior.sillon.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Turno individual del historial de conversación enviado al chatbot.
 */
public record TurnoChatDto(
        @NotBlank(message = "El rol es obligatorio")
        @Pattern(regexp = "(?i)^(CLIENTE|ASISTENTE)$", message = "El rol debe ser CLIENTE o ASISTENTE")
        String rol,
        @NotBlank(message = "El texto es obligatorio")
        @Size(max = 500, message = "El texto no puede superar 500 caracteres")
        String texto
) {

    public boolean esCliente() {
        return rol != null && "CLIENTE".equalsIgnoreCase(rol.trim());
    }

    public boolean esRolValido() {
        if (rol == null || rol.isBlank()) {
            return false;
        }
        String normalizado = rol.trim();
        return "CLIENTE".equalsIgnoreCase(normalizado) || "ASISTENTE".equalsIgnoreCase(normalizado);
    }
}
