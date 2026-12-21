package com.devsenior.salon.salon.dto;

import java.time.LocalTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ConfiguracionSalonRequest(

        @NotNull(message = "La hora de apertura es obligatoria")
        LocalTime horaApertura,

        @NotNull(message = "La hora de cierre es obligatoria")
        LocalTime horaCierre,

        @NotNull(message = "Debe indicar si el salón abre los domingos")
        Boolean abreDomingos,

        @NotNull(message = "El intervalo de agenda es obligatorio")
        @Min(
                value = 15,
                message = "El intervalo debe ser mínimo de 15 minutos"
        )
        @Max(
                value = 60,
                message = "El intervalo debe ser máximo de 60 minutos"
        )
        Integer intervaloMinutos
) {
}