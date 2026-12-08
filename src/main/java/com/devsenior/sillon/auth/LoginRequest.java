package com.devsenior.sillon.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "es obligatorio")
        @Email(message = "debe tener un formato válido")
        String email,

        @NotBlank(message = "es obligatorio")
        String password
) {
}
