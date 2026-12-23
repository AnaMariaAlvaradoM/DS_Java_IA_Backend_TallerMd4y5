package com.devsenior.salon.salon.dto;

import java.time.LocalDateTime;

import com.devsenior.salon.salon.model.TipoPlan;

public record SalonResponse(
        Long id,
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        TipoPlan plan,
        Integer creditosIa,
        ConfiguracionSalonResponse configuracion,
        LocalDateTime fechaCreacion
) {
}