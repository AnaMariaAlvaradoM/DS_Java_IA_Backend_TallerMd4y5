package com.devsenior.sillon.chat;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @NotBlank @Size(max = 100) String clienteNombre,
        @NotBlank @Size(max = 120) String clienteContacto,
        @Valid @NotEmpty @Size(max = 20) List<@NotNull TurnoChat> historial) {
}
