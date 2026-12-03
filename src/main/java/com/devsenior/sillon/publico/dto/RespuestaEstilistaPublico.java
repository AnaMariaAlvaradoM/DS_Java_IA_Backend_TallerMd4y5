package com.devsenior.sillon.publico.dto;

import java.util.List;

/**
 * Datos públicos de un estilista activo del salón, sin correo ni contraseña.
 */
public record RespuestaEstilistaPublico(
        Long id,
        String nombre,
        List<Long> servicioIds
) {
}
