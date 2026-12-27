package com.devsenior.sillon.cita;

import java.time.LocalDateTime;

/** Tiempo que ocupa una cita. */
public record Intervalo(LocalDateTime inicio, LocalDateTime fin) {

    /** Si una cita empieza justo cuando termina la otra, no se cruzan. */
    public boolean seCruzaCon(Intervalo otro) {
        return inicio.isBefore(otro.fin) && fin.isAfter(otro.inicio);
    }
}
