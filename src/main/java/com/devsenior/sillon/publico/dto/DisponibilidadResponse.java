package com.devsenior.sillon.publico.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record DisponibilidadResponse(

        LocalDate fecha,

        String servicio,

        String estilista,

        int duracionMinutos,

        @JsonFormat(pattern = "HH:mm:ss")
        List<LocalTime> horariosLibres

) {
}