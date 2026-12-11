package com.devsenior.sillon.cita;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EstadoCitaTest {

    @ParameterizedTest(
            name = "{0} -> {1}: permitido = {2}"
    )
    @CsvSource({
            "PENDIENTE, PENDIENTE, false",
            "PENDIENTE, CONFIRMADA, true",
            "PENDIENTE, COMPLETADA, false",
            "PENDIENTE, CANCELADA, true",
            "PENDIENTE, NO_ASISTIO, false",

            "CONFIRMADA, PENDIENTE, false",
            "CONFIRMADA, CONFIRMADA, false",
            "CONFIRMADA, COMPLETADA, true",
            "CONFIRMADA, CANCELADA, true",
            "CONFIRMADA, NO_ASISTIO, true",

            "COMPLETADA, PENDIENTE, false",
            "COMPLETADA, CONFIRMADA, false",
            "COMPLETADA, COMPLETADA, false",
            "COMPLETADA, CANCELADA, false",
            "COMPLETADA, NO_ASISTIO, false",

            "CANCELADA, PENDIENTE, false",
            "CANCELADA, CONFIRMADA, false",
            "CANCELADA, COMPLETADA, false",
            "CANCELADA, CANCELADA, false",
            "CANCELADA, NO_ASISTIO, false",

            "NO_ASISTIO, PENDIENTE, false",
            "NO_ASISTIO, CONFIRMADA, false",
            "NO_ASISTIO, COMPLETADA, false",
            "NO_ASISTIO, CANCELADA, false",
            "NO_ASISTIO, NO_ASISTIO, false"
    })
    void debeRespetarTransicionesDeEstado(
            EstadoCita origen,
            EstadoCita destino,
            boolean esperado) {

        assertEquals(
                esperado,
                origen.puedeCambiarA(destino)
        );
    }

    @ParameterizedTest(
            name = "{0}: ocupa agenda = {1}"
    )
    @CsvSource({
            "PENDIENTE, true",
            "CONFIRMADA, true",
            "COMPLETADA, false",
            "CANCELADA, false",
            "NO_ASISTIO, false"
    })
    void debeDeterminarSiElEstadoOcupaAgenda(
            EstadoCita estado,
            boolean esperado) {

        assertEquals(
                esperado,
                estado.ocupaAgenda()
        );
    }
}