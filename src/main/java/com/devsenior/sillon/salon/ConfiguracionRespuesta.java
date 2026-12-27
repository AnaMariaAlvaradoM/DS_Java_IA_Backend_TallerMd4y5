package com.devsenior.sillon.salon;

import java.time.LocalTime;

public record ConfiguracionRespuesta(LocalTime horaApertura, LocalTime horaCierre, boolean abreDomingos,
        int intervaloMinutos) {

    static ConfiguracionRespuesta de(ConfiguracionSalon configuracion) {
        return new ConfiguracionRespuesta(configuracion.getHoraApertura(), configuracion.getHoraCierre(),
                configuracion.isAbreDomingos(), configuracion.getIntervaloMinutos());
    }
}
