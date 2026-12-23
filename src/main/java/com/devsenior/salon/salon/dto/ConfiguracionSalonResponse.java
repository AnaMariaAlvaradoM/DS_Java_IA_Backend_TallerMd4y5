package com.devsenior.salon.salon.dto;

import java.time.LocalTime;

public record ConfiguracionSalonResponse(
        LocalTime horaApertura,
        LocalTime horaCierre,
        Boolean abreDomingos,
        Integer intervaloMinutos
) {
}