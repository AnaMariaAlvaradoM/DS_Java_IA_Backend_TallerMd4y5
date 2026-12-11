package com.devsenior.sillon.publico.dto;

import java.math.BigDecimal;

public record ServicioPublicoResponse(
        Long id,
        String nombre,
        String descripcion,
        Integer duracionMinutos,
        int precio
) {
}