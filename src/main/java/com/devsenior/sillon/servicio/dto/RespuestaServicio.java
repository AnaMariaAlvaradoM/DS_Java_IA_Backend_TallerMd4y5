package com.devsenior.sillon.servicio.dto;

/**
 * Representación pública e interna de un servicio del salón.
 */
public record RespuestaServicio(
        Long id,
        String nombre,
        String descripcion,
        int duracionMinutos,
        int precio,
        boolean activo
) {
}
