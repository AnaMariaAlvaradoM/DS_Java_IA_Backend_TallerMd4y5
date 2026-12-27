package com.devsenior.sillon.cita;

import java.util.List;
import java.util.stream.Stream;

/** Estados de una cita y los cambios permitidos entre ellos (SPEC.md, sección 4.4). */
public enum EstadoCita {
    PENDIENTE,
    CONFIRMADA,
    COMPLETADA,
    CANCELADA,
    NO_ASISTIO;

    public boolean puedeCambiarA(EstadoCita destino) {
        return switch (this) {
            case PENDIENTE -> destino == CONFIRMADA || destino == CANCELADA;
            case CONFIRMADA -> destino == COMPLETADA || destino == CANCELADA || destino == NO_ASISTIO;
            case COMPLETADA, CANCELADA, NO_ASISTIO -> false;
        };
    }

    /** Una cita cancelada o terminada deja libre su hora. */
    public boolean ocupaAgenda() {
        return this == PENDIENTE || this == CONFIRMADA;
    }

    public static List<EstadoCita> queOcupanAgenda() {
        return Stream.of(values()).filter(EstadoCita::ocupaAgenda).toList();
    }
}
