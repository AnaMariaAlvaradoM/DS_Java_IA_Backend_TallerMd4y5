package com.devsenior.sillon.compartido.configuracion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Configuración del reloj del sistema fijado a la zona horaria del negocio.
 */
@Configuration
public class ConfiguracionReloj {

    @Bean
    public Clock reloj(@Value("${sillon.negocio.zona-horaria}") String zonaHoraria) {
        return Clock.system(ZoneId.of(zonaHoraria));
    }
}
