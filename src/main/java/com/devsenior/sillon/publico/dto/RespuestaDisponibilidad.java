package com.devsenior.sillon.publico.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Horarios disponibles para un servicio y estilista en una fecha determinada.
 */
public record RespuestaDisponibilidad(
        LocalDate fecha,
        String servicio,
        String estilista,
        int duracionMinutos,
        List<LocalTime> horariosLibres
) {
}
