package com.devsenior.sillon.salon.dto;

import java.time.LocalTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ConfiguracionRequest(
        @NotNull(message = "es obligatoria")
        LocalTime horaApertura,

        @NotNull(message = "es obligatoria")
        LocalTime horaCierre,

        @NotNull(message = "es obligatorio")
        Boolean abreDomingos,

        @NotNull(message = "es obligatorio")
        @Min(value = 15, message = "debe ser de al menos 15 minutos")
        @Max(value = 60, message = "debe ser de máximo 60 minutos")
        Integer intervaloMinutos
) {
}
