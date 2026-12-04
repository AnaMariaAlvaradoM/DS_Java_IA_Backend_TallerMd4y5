package com.devsenior.sillon.auth.dto;

import com.devsenior.sillon.usuario.Rol;

/**
 * Respuesta entregada al registrar un salón o iniciar sesión.
 */
public record AuthResponse(
        String token,
        String tipo,
        long expiraEnMinutos,
        Long usuarioId,
        String nombre,
        Rol rol,
        Long salonId,
        String salonSlug
) {
}
