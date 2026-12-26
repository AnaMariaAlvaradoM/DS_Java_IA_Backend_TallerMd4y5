package com.devsenior.sillon.cita;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EstadoCitaTest {

    private static final Set<String> PERMITIDOS = Set.of(
            "PENDIENTE-CONFIRMADA", "PENDIENTE-CANCELADA",
            "CONFIRMADA-COMPLETADA", "CONFIRMADA-CANCELADA", "CONFIRMADA-NO_ASISTIO");

    @ParameterizedTest(name = "{0} a {1}")
    @MethodSource("combinaciones")
    void soloSePermitenLosCincoCambiosDelSpec(EstadoCita origen, EstadoCita destino) {
        assertThat(origen.puedeCambiarA(destino)).isEqualTo(PERMITIDOS.contains(origen + "-" + destino));
    }

    static Stream<Arguments> combinaciones() {
        return Stream.of(EstadoCita.values())
                .flatMap(origen -> Stream.of(EstadoCita.values()).map(destino -> Arguments.of(origen, destino)));
    }

    @Test
    void soloPendienteYConfirmadaOcupanAgenda() {
        assertThat(EstadoCita.queOcupanAgenda()).containsExactly(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);
    }
}
