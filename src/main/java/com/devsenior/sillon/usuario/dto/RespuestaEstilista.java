package com.devsenior.sillon.usuario.dto;

import java.util.List;

/**
 * Datos públicos/internos de un estilista del salón, sin exponer contraseña.
 */
public record RespuestaEstilista(
        Long id,
        String nombre,
        String email,
        boolean activo,
        List<String> servicios
) {
}
