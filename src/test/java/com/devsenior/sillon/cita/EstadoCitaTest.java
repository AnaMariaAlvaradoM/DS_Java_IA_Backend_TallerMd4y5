package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EstadoCitaTest {

    @ParameterizedTest(name = "{0} → {1} está permitida")
    @CsvSource({
            "PENDIENTE, CONFIRMADA",
            "PENDIENTE, CANCELADA",
            "CONFIRMADA, COMPLETADA",
            "CONFIRMADA, CANCELADA",
            "CONFIRMADA, NO_ASISTIO"
    })
    void puedeCambiarA_transicionesPermitidas(EstadoCita origen, EstadoCita destino) {
        assertTrue(origen.puedeCambiarA(destino));
    }

    @ParameterizedTest(name = "{0} → {1} está bloqueada")
    @CsvSource({
            "CONFIRMADA, PENDIENTE",
            "PENDIENTE, COMPLETADA",
            "PENDIENTE, NO_ASISTIO",
            "PENDIENTE, PENDIENTE",
            "COMPLETADA, CANCELADA",
            "COMPLETADA, PENDIENTE",
            "CANCELADA, CONFIRMADA",
            "NO_ASISTIO, COMPLETADA"
    })
    void puedeCambiarA_transicionesBloqueadas(EstadoCita origen, EstadoCita destino) {
        assertFalse(origen.puedeCambiarA(destino));
    }

    @Test
    void ocupaAgenda_soloPendienteYConfirmada() {
        assertTrue(EstadoCita.PENDIENTE.ocupaAgenda());
        assertTrue(EstadoCita.CONFIRMADA.ocupaAgenda());
        assertFalse(EstadoCita.COMPLETADA.ocupaAgenda());
        assertFalse(EstadoCita.CANCELADA.ocupaAgenda());
        assertFalse(EstadoCita.NO_ASISTIO.ocupaAgenda());
    }
}
