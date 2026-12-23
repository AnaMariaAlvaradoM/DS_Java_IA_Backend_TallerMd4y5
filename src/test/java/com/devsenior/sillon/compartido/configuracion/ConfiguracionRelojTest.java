package com.devsenior.sillon.compartido.configuracion;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfiguracionRelojTest {

    @Test
    void debeCrearRelojEnZonaHorariaAmericaBogota() {
        ConfiguracionReloj configuracion = new ConfiguracionReloj();

        Clock reloj = configuracion.reloj("America/Bogota");

        assertEquals(ZoneId.of("America/Bogota"), reloj.getZone());
    }
}
