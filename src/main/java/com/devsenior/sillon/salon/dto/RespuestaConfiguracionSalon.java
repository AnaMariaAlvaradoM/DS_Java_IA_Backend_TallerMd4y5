package com.devsenior.sillon.salon.dto;

import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalTime;

/**
 * Representación de la configuración de horario del salón en respuestas de la API.
 */
public record RespuestaConfiguracionSalon(
        @JsonFormat(pattern = "HH:mm:ss") LocalTime horaApertura,
        @JsonFormat(pattern = "HH:mm:ss") LocalTime horaCierre,
        boolean abreDomingos,
        int intervaloMinutos
) {
    public static RespuestaConfiguracionSalon desde(ConfiguracionSalon configuracion) {
        if (configuracion == null) {
            return null;
        }
        return new RespuestaConfiguracionSalon(
                configuracion.getHoraApertura(),
                configuracion.getHoraCierre(),
                configuracion.isAbreDomingo(),
                configuracion.getIntervaloMinutos()
        );
    }
}
