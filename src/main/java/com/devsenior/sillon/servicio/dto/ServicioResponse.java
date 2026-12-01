package com.devsenior.sillon.servicio.dto;

/**
 * Datos públicos y administrativos de un servicio del catálogo.
 */
public record ServicioResponse(
        Long id,
        String nombre,
        String descripcion,
        int duracionMinutos,
        int precio,
        boolean activo
) {
}
