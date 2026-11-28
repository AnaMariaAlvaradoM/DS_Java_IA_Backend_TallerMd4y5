package com.devsenior.sillon.chat.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * El historial completo llega en cada petición: el modelo no recuerda nada entre mensajes.
 */
public record ChatRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "debe tener máximo 100 caracteres")
        String clienteNombre,

        @NotBlank(message = "es obligatorio")
        @Size(max = 120, message = "debe tener máximo 120 caracteres")
        String clienteContacto,

        @NotNull(message = "es obligatorio")
        @Size(min = 1, max = 20, message = "debe tener de 1 a 20 turnos")
        List<@Valid @NotNull(message = "no puede tener turnos vacíos") Turno> historial
) {

    public enum RolTurno {
        CLIENTE,
        ASISTENTE
    }

    public record Turno(
            @NotNull(message = "es obligatorio")
            RolTurno rol,

            @NotBlank(message = "es obligatorio")
            @Size(max = 500, message = "debe tener máximo 500 caracteres")
            String texto
    ) {
    }
}
