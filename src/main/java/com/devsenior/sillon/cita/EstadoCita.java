package com.devsenior.sillon.cita;

import java.util.Arrays;
import java.util.List;

public enum EstadoCita {
    PENDIENTE,
    CONFIRMADA,
    COMPLETADA,
    CANCELADA,
    NO_ASISTIO;

    public boolean puedePasarA(EstadoCita destino) {
        return switch (this) {
            case PENDIENTE -> destino == CONFIRMADA || destino == CANCELADA;
            case CONFIRMADA -> destino == COMPLETADA || destino == CANCELADA || destino == NO_ASISTIO;
            default -> false;
        };
    }

    public boolean ocupaAgenda() {
        return this == PENDIENTE || this == CONFIRMADA;
    }

    public static List<EstadoCita> ocupantes() {
        return Arrays.stream(values()).filter(EstadoCita::ocupaAgenda).toList();
    }
}