package com.devsenior.sillon.salon.dto;

import com.devsenior.sillon.salon.Plan;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record SalonResponse(

        Long id,
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        Plan plan,
        int creditosIa,
        ConfiguracionSalonResponse configuracion,

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime fechaCreacion

) {}