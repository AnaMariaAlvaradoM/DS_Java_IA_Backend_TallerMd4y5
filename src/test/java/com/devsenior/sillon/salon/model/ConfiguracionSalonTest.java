package com.devsenior.sillon.salon.model;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ConfiguracionSalonTest {

    @Test
    void porDefectoDebeRetornarHorarioEstandarDelNegocio() {
        ConfiguracionSalon configuracion = ConfiguracionSalon.porDefecto();

        assertEquals(LocalTime.of(8, 0), configuracion.getHoraApertura());
        assertEquals(LocalTime.of(19, 0), configuracion.getHoraCierre());
        assertFalse(configuracion.isAbreDomingo());
        assertEquals(30, configuracion.getIntervaloMinutos());
    }
}
