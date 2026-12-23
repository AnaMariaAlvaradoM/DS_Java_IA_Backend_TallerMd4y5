package com.devsenior.salon.publico.dto;

public record ServicioPublicoResponse(
        Long id,
        String nombre,
        String descripcion,
        Integer duracionMinutos,
        Integer precio
) {
}