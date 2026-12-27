package com.devsenior.sillon.cita;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record DisponibilidadRespuesta(LocalDate fecha, String servicio, String estilista, int duracionMinutos,
        List<LocalTime> horariosLibres) {
}
