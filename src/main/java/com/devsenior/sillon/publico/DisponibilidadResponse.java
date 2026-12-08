package com.devsenior.sillon.publico;

import java.time.LocalDate;
import java.util.List;

public record DisponibilidadResponse(
        LocalDate fecha,
        ServicioResumen servicio,
        EstilistaResumen estilista,
        int duracionMinutos,
        List<String> horariosLibres
) {
    public record ServicioResumen(Long id, String nombre) {
    }

    public record EstilistaResumen(Long id, String nombre) {
    }
}
