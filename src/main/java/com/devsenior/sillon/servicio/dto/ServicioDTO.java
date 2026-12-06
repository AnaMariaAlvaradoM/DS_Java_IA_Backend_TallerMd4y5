package com.devsenior.sillon.servicio.dto;

public record ServicioDTO(
        Long id,
        String nombre,
        String descripcion,
        int duracionMinutos,
        int precio,
        boolean activo
) {
}
