package com.devsenior.sillon.cita;

/**
 * Estados posibles del ciclo de vida de una cita dentro de un salón.
 */
public enum EstadoCita {
    PENDIENTE,
    CONFIRMADA,
    COMPLETADA,
    CANCELADA,
    NO_ASISTIO;

    /**
     * Valida si la transición hacia {@code destino} está permitida por la máquina de estados.
     */
    public boolean puedeTransicionarA(EstadoCita destino) {
        if (destino == null) {
            return false;
        }
        return switch (this) {
            case PENDIENTE -> destino == CONFIRMADA || destino == CANCELADA;
            case CONFIRMADA -> destino == COMPLETADA || destino == CANCELADA || destino == NO_ASISTIO;
            case COMPLETADA, CANCELADA, NO_ASISTIO -> false;
        };
    }

    /**
     * Indica si el estado bloquea el horario del estilista frente a otras citas.
     */
    public boolean ocupaAgenda() {
        return this == PENDIENTE || this == CONFIRMADA;
    }
}
