package com.devsenior.sillon.auth.dto;

import com.devsenior.sillon.usuario.model.Rol;

/**
 * Respuesta estándar de autenticación con el token JWT y datos del usuario.
 */
public record RespuestaAuth(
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
