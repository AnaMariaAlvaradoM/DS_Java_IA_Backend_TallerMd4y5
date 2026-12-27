package com.devsenior.sillon.compartido;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneId;

import org.junit.jupiter.api.Test;

class RelojConfigTest {

    @Test
    void usaLaZonaHorariaDelNegocio() {
        assertThat(new RelojConfig().reloj("America/Bogota").getZone()).isEqualTo(ZoneId.of("America/Bogota"));
    }
}
