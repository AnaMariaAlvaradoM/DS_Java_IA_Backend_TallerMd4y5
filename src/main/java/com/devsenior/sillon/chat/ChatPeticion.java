package com.devsenior.sillon.chat;

import java.util.List;

import com.devsenior.sillon.ia.RolMensaje;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** La IA no recuerda: la conversación completa llega en cada petición. */
public record ChatPeticion(
        @NotBlank @Size(max = 100) String clienteNombre,
        @NotBlank @Size(max = 120) String clienteContacto,
        @NotNull @Size(min = 1, max = 20) List<@NotNull @Valid Turno> historial) {

    public record Turno(@NotNull RolMensaje rol, @NotBlank @Size(max = 500) String texto) {
    }
}
