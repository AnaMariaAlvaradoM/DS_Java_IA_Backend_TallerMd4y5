package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EstadoCitaTest {

    @ParameterizedTest(name = "{0} -> {1} permitida")
    @MethodSource("transicionesPermitidas")
    void permiteLasTransicionesValidas(EstadoCita origen, EstadoCita destino) {
        assertTrue(origen.puedeCambiarA(destino));
    }

    @ParameterizedTest(name = "{0} -> {1} bloqueada")
    @MethodSource("transicionesBloqueadas")
    void rechazaLasTransicionesInvalidas(EstadoCita origen, EstadoCita destino) {
        assertFalse(origen.puedeCambiarA(destino));
    }

    @Test
    void rechazaCualquierDestinoNulo() {
        for (EstadoCita origen : EstadoCita.values()) {
            assertFalse(origen.puedeCambiarA(null));
        }
    }

    static Stream<Arguments> transicionesPermitidas() {
        return Stream.of(
                Arguments.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA),
                Arguments.of(EstadoCita.PENDIENTE, EstadoCita.CANCELADA),
                Arguments.of(EstadoCita.CONFIRMADA, EstadoCita.COMPLETADA),
                Arguments.of(EstadoCita.CONFIRMADA, EstadoCita.CANCELADA),
                Arguments.of(EstadoCita.CONFIRMADA, EstadoCita.NO_ASISTIO));
    }

    static Stream<Arguments> transicionesBloqueadas() {
        return Stream.of(
                Arguments.of(EstadoCita.PENDIENTE, EstadoCita.COMPLETADA),
                Arguments.of(EstadoCita.PENDIENTE, EstadoCita.NO_ASISTIO),
                Arguments.of(EstadoCita.CONFIRMADA, EstadoCita.PENDIENTE),
                Arguments.of(EstadoCita.COMPLETADA, EstadoCita.CONFIRMADA),
                Arguments.of(EstadoCita.CANCELADA, EstadoCita.CONFIRMADA),
                Arguments.of(EstadoCita.NO_ASISTIO, EstadoCita.COMPLETADA));
    }
}
