package com.devsenior.sillon.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Credenciales de entrada para iniciar sesión.
 */
public record LoginRequest(
        @NotBlank(message = "es obligatorio")
        String email,

        @NotBlank(message = "es obligatorio")
        String password
) {
}
