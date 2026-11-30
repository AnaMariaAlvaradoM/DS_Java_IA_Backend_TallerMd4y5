package com.devsenior.sillon.compartido.configuracion;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;


// Indica que la clase contiene configuraciones de Spring
@Configuration
public class RelojConfig {

    // Registra el objeto retornando el contenedor de Spring
    @Bean
    public Clock reloj() {
        // Crea un reloj que utiliza la zona horaria de Bogotá, Colombia
        return Clock.system(ZoneId.of("America/Bogota"));
    }
}
