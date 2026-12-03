package com.devsenior.sillon.publico.dto;

/**
 * Datos públicos de un servicio activo del salón.
 */
public record RespuestaServicioPublico(
        Long id,
        String nombre,
        String descripcion,
        int duracionMinutos,
        int precio
) {
}
