package com.devsenior.sillon.usuario.dto;

import java.util.List;

/**
 * Datos de salida de un estilista del salón (sin exponer contraseña).
 */
public record EstilistaResponse(
        Long id,
        String nombre,
        String email,
        boolean activo,
        List<String> servicios
) {
}
