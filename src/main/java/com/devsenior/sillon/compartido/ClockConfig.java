package com.devsenior.sillon.compartido;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Reloj del sistema con la zona horaria del negocio. Render corre en UTC: sin este reloj,
 * una cita de esta noche en Bogotá podría rechazarse como "en el pasado".
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${sillon.zona-horaria}") String zonaHoraria) {
        return Clock.system(ZoneId.of(zonaHoraria));
    }
}
