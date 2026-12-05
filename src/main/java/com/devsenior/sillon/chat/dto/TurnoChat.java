package com.devsenior.sillon.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Turno individual dentro del historial enviado al chatbot.
 */
public record TurnoChat(
        @NotNull(message = "El rol del turno es obligatorio")
        RolTurno rol,

        @NotBlank(message = "El texto del turno es obligatorio")
        @Size(max = 500, message = "El texto del turno no puede superar 500 caracteres")
        String texto
) {
}
