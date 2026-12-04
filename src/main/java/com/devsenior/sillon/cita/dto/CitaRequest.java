package com.devsenior.sillon.cita.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Lo usan la cita creada por el salón (POST /api/citas) y la reserva en línea (POST …/reservas).
 */
public record CitaRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "debe tener máximo 100 caracteres")
        String clienteNombre,

        @NotBlank(message = "es obligatorio")
        @Size(min = 7, max = 30, message = "debe tener entre 7 y 30 caracteres")
        String clienteTelefono,

        @NotNull(message = "es obligatorio")
        Long servicioId,

        @NotNull(message = "es obligatorio")
        Long estilistaId,

        @NotNull(message = "es obligatorio")
        LocalDateTime inicio,

        @Size(max = 300, message = "debe tener máximo 300 caracteres")
        String nota
) {
}
