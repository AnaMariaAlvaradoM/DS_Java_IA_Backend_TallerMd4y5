package com.devsenior.salon.chat.dto;

import com.devsenior.salon.chat.model.RolTurnoChat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TurnoChatRequest(

        @NotNull(message = "El rol del turno es obligatorio")
        RolTurnoChat rol,

        @NotBlank(message = "El texto del turno es obligatorio")
        @Size(
                max = 500,
                message = "El texto del turno no puede superar 500 caracteres"
        )
        String texto
) {
}