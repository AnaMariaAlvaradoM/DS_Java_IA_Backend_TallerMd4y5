package com.devsenior.sillon.cita.dto;

import com.devsenior.sillon.cita.EstadoCita;
import jakarta.validation.constraints.NotNull;

/**
 * Datos de entrada para cambiar el estado de una cita.
 */
public record CambiarEstadoCitaRequest(
        @NotNull(message = "El estado es obligatorio")
        EstadoCita estado
) {
}
