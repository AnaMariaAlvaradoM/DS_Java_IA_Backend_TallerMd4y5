package com.devsenior.sillon.compartido.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura el reloj oficial del negocio con la zona horaria parametrizada.
 */
@Configuration
public class ConfiguracionReloj {

    @Bean
    public Clock clock(@Value("${sillon.zona-horaria:America/Bogota}") String zonaHoraria) {
        return Clock.system(ZoneId.of(zonaHoraria));
    }
}
