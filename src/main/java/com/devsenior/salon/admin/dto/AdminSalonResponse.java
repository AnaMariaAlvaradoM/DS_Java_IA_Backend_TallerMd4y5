package com.devsenior.salon.admin.dto;

import java.time.LocalDateTime;

import com.devsenior.salon.salon.model.TipoPlan;

public record AdminSalonResponse(
        Long id,
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        TipoPlan plan,
        Integer creditosIa,
        LocalDateTime fechaCreacion
) {
}