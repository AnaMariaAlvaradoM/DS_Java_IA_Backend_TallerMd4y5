package com.devsenior.sillon.publico.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Horarios libres calculados para un servicio, estilista y fecha determinados.
 */
public record DisponibilidadResponse(
        LocalDate fecha,
        String servicio,
        String estilista,
        int duracionMinutos,
        List<LocalTime> horariosLibres
) {
}
