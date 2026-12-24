package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EstadoCitaTest {

    @ParameterizedTest
    @MethodSource("transicionesPermitidas")
    void permiteLasCincoTransicionesValidas(EstadoCita desde, EstadoCita hacia) {
        assertTrue(desde.puedeTransicionarA(hacia));
    }

    @ParameterizedTest
    @MethodSource("transicionesBloqueadas")
    void bloqueaTransicionesInvalidas(EstadoCita desde, EstadoCita hacia) {
        assertFalse(desde.puedeTransicionarA(hacia));
    }

    @Test
    void ocupaAgendaSoloParaPendienteYConfirmada() {
        assertTrue(EstadoCita.PENDIENTE.ocupaAgenda());
        assertTrue(EstadoCita.CONFIRMADA.ocupaAgenda());
        assertFalse(EstadoCita.COMPLETADA.ocupaAgenda());
        assertFalse(EstadoCita.CANCELADA.ocupaAgenda());
        assertFalse(EstadoCita.NO_ASISTIO.ocupaAgenda());
    }

    private static Stream<Arguments> transicionesPermitidas() {
        return Stream.of(
                Arguments.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA),
                Arguments.of(EstadoCita.PENDIENTE, EstadoCita.CANCELADA),
                Arguments.of(EstadoCita.CONFIRMADA, EstadoCita.COMPLETADA),
                Arguments.of(EstadoCita.CONFIRMADA, EstadoCita.CANCELADA),
                Arguments.of(EstadoCita.CONFIRMADA, EstadoCita.NO_ASISTIO)
        );
    }

    private static Stream<Arguments> transicionesBloqueadas() {
        return Stream.of(
                Arguments.of(EstadoCita.PENDIENTE, EstadoCita.COMPLETADA),
                Arguments.of(EstadoCita.PENDIENTE, EstadoCita.NO_ASISTIO),
                Arguments.of(EstadoCita.CONFIRMADA, EstadoCita.PENDIENTE),
                Arguments.of(EstadoCita.COMPLETADA, EstadoCita.CONFIRMADA),
                Arguments.of(EstadoCita.COMPLETADA, EstadoCita.CANCELADA),
                Arguments.of(EstadoCita.CANCELADA, EstadoCita.CONFIRMADA),
                Arguments.of(EstadoCita.NO_ASISTIO, EstadoCita.CONFIRMADA),
                Arguments.of(EstadoCita.PENDIENTE, null)
        );
    }
}
