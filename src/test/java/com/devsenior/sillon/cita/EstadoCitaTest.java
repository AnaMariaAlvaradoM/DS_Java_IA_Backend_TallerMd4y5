package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EstadoCitaTest {

    @ParameterizedTest
    @CsvSource({
            "PENDIENTE, CONFIRMADA",
            "PENDIENTE, CANCELADA",
            "CONFIRMADA, COMPLETADA",
            "CONFIRMADA, CANCELADA",
            "CONFIRMADA, NO_ASISTIO"
    })
    void transicionesPermitidas(EstadoCita origen, EstadoCita destino) {
        assertTrue(origen.puedeCambiarA(destino));
    }

    @ParameterizedTest
    @CsvSource({
            "PENDIENTE, COMPLETADA",
            "PENDIENTE, NO_ASISTIO",
            "PENDIENTE, PENDIENTE",
            "CONFIRMADA, PENDIENTE",
            "CONFIRMADA, CONFIRMADA",
            "COMPLETADA, PENDIENTE",
            "COMPLETADA, CONFIRMADA",
            "COMPLETADA, CANCELADA",
            "COMPLETADA, NO_ASISTIO",
            "CANCELADA, PENDIENTE",
            "CANCELADA, CONFIRMADA",
            "CANCELADA, COMPLETADA",
            "CANCELADA, NO_ASISTIO",
            "NO_ASISTIO, PENDIENTE",
            "NO_ASISTIO, CONFIRMADA",
            "NO_ASISTIO, COMPLETADA",
            "NO_ASISTIO, CANCELADA",
            "NO_ASISTIO, NO_ASISTIO",
            "COMPLETADA, COMPLETADA",
            "CANCELADA, CANCELADA"
    })
    void transicionesBloqueadas(EstadoCita origen, EstadoCita destino) {
        assertFalse(origen.puedeCambiarA(destino));
    }

    @ParameterizedTest
    @CsvSource({
            "PENDIENTE, true",
            "CONFIRMADA, true",
            "COMPLETADA, false",
            "CANCELADA, false",
            "NO_ASISTIO, false"
    })
    void ocupaAgenda(EstadoCita estado, boolean esperado) {
        assertEquals(esperado, estado.ocupaAgenda());
    }
}
