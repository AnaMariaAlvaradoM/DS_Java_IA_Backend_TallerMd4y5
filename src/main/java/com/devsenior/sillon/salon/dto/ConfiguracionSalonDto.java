package com.devsenior.sillon.salon.dto;

import java.time.LocalTime;

/**
 * Representación de respuesta de la configuración operativa del salón.
 */
public record ConfiguracionSalonDto(
        LocalTime horaApertura,
        LocalTime horaCierre,
        boolean abreDomingos,
        int intervaloMinutos
) {
}
