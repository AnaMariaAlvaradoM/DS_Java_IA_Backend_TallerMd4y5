package com.devsenior.sillon.cita.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstadoCitaTest {

    @Test
    void pendienteSoloPuedeCambiarAConfirmadaOCancelada() {
        assertTrue(EstadoCita.PENDIENTE.puedeCambiarA(EstadoCita.CONFIRMADA));
        assertTrue(EstadoCita.PENDIENTE.puedeCambiarA(EstadoCita.CANCELADA));

        assertFalse(EstadoCita.PENDIENTE.puedeCambiarA(EstadoCita.PENDIENTE));
        assertFalse(EstadoCita.PENDIENTE.puedeCambiarA(EstadoCita.COMPLETADA));
        assertFalse(EstadoCita.PENDIENTE.puedeCambiarA(EstadoCita.NO_ASISTIO));
        assertFalse(EstadoCita.PENDIENTE.puedeCambiarA(null));
    }

    @Test
    void confirmadaSoloPuedeCambiarACompletadaCanceladaONoAsistio() {
        assertTrue(EstadoCita.CONFIRMADA.puedeCambiarA(EstadoCita.COMPLETADA));
        assertTrue(EstadoCita.CONFIRMADA.puedeCambiarA(EstadoCita.CANCELADA));
        assertTrue(EstadoCita.CONFIRMADA.puedeCambiarA(EstadoCita.NO_ASISTIO));

        assertFalse(EstadoCita.CONFIRMADA.puedeCambiarA(EstadoCita.PENDIENTE));
        assertFalse(EstadoCita.CONFIRMADA.puedeCambiarA(EstadoCita.CONFIRMADA));
        assertFalse(EstadoCita.CONFIRMADA.puedeCambiarA(null));
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCita.class, names = {"COMPLETADA", "CANCELADA", "NO_ASISTIO"})
    void estadosFinalesNoPuedenCambiarANingunEstado(EstadoCita estadoFinal) {
        for (EstadoCita destino : EstadoCita.values()) {
            assertFalse(estadoFinal.puedeCambiarA(destino));
        }
        assertFalse(estadoFinal.puedeCambiarA(null));
    }

    @ParameterizedTest
    @CsvSource({
            "PENDIENTE, CONFIRMADA",
            "PENDIENTE, CANCELADA",
            "CONFIRMADA, COMPLETADA",
            "CONFIRMADA, CANCELADA",
            "CONFIRMADA, NO_ASISTIO"
    })
    void transicionesPermitidasDebenSerValidas(EstadoCita origen, EstadoCita destino) {
        assertTrue(origen.puedeCambiarA(destino));
    }

    @ParameterizedTest
    @CsvSource({
            "PENDIENTE, PENDIENTE",
            "PENDIENTE, COMPLETADA",
            "PENDIENTE, NO_ASISTIO",
            "CONFIRMADA, PENDIENTE",
            "CONFIRMADA, CONFIRMADA",
            "COMPLETADA, CONFIRMADA",
            "CANCELADA, PENDIENTE",
            "NO_ASISTIO, CONFIRMADA"
    })
    void transicionesBloqueadasDebenSerInvalidas(EstadoCita origen, EstadoCita destino) {
        assertFalse(origen.puedeCambiarA(destino));
    }

    @Test
    void ocupaAgendaSoloParaPendienteYConfirmada() {
        assertTrue(EstadoCita.PENDIENTE.ocupaAgenda());
        assertTrue(EstadoCita.CONFIRMADA.ocupaAgenda());

        assertFalse(EstadoCita.COMPLETADA.ocupaAgenda());
        assertFalse(EstadoCita.CANCELADA.ocupaAgenda());
        assertFalse(EstadoCita.NO_ASISTIO.ocupaAgenda());
    }
}
