package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EstadoCitaTest {

    @ParameterizedTest(name = "{0} puede pasar a {1}")
    @CsvSource({
            "PENDIENTE,CONFIRMADA",
            "PENDIENTE,CANCELADA",
            "CONFIRMADA,COMPLETADA",
            "CONFIRMADA,CANCELADA",
            "CONFIRMADA,NO_ASISTIO"
    })
    void transicionesPermitidas(EstadoCita desde, EstadoCita hacia) {
        assertTrue(desde.puedePasarA(hacia));
    }

    @ParameterizedTest(name = "{0} NO puede pasar a {1}")
    @CsvSource({
            "PENDIENTE,COMPLETADA",
            "PENDIENTE,NO_ASISTIO",
            "PENDIENTE,PENDIENTE",
            "CONFIRMADA,PENDIENTE",
            "COMPLETADA,CONFIRMADA",
            "COMPLETADA,CANCELADA",
            "CANCELADA,CONFIRMADA",
            "NO_ASISTIO,COMPLETADA"
    })
    void transicionesBloqueadas(EstadoCita desde, EstadoCita hacia) {
        assertFalse(desde.puedePasarA(hacia));
    }

    @Test
    void soloPendienteYConfirmadaOcupanAgenda() {
        assertTrue(EstadoCita.PENDIENTE.ocupaAgenda());
        assertTrue(EstadoCita.CONFIRMADA.ocupaAgenda());
        assertFalse(EstadoCita.COMPLETADA.ocupaAgenda());
        assertFalse(EstadoCita.CANCELADA.ocupaAgenda());
        assertFalse(EstadoCita.NO_ASISTIO.ocupaAgenda());
    }

    @Test
    void ocupantesDevuelveLosDosEstados() {
        assertEquals(List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA), EstadoCita.ocupantes());
    }
}