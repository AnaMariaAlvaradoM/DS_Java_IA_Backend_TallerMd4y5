package com.devsenior.sillon.salon.dto;

import java.time.LocalDateTime;

import com.devsenior.sillon.salon.Plan;

public record SalonDTO(
        Long id,
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        Plan plan,
        int creditosIa,
        ConfiguracionDTO configuracion,
        LocalDateTime fechaCreacion
) {
}
