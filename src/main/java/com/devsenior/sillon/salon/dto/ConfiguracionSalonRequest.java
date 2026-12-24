package com.devsenior.sillon.salon.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

/**
 * Datos obligatorios para actualizar la configuración de horario del salón.
 */
public record ConfiguracionSalonRequest(
        @NotNull(message = "es obligatorio")
        LocalTime horaApertura,

        @NotNull(message = "es obligatorio")
        LocalTime horaCierre,

        @NotNull(message = "es obligatorio")
        Boolean abreDomingos,

        @NotNull(message = "es obligatorio")
        @Min(value = 15, message = "debe ser mínimo 15 minutos")
        @Max(value = 60, message = "debe ser máximo 60 minutos")
        Integer intervaloMinutos
) {
}
