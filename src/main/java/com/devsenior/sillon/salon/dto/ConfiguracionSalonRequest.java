package com.devsenior.sillon.salon.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import java.time.LocalTime;

public record ConfiguracionSalonRequest(

        @NotNull
        LocalTime horaApertura,

        @NotNull
        LocalTime horaCierre,

        @NotNull
        Boolean abreDomingos,

        @NotNull
        @Min(15)
        @Max(60)
        Integer intervaloMinutos

) {}
