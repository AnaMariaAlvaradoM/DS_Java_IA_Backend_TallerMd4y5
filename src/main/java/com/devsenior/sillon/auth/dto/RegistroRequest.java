package com.devsenior.sillon.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para registrar un nuevo salón junto con su usuario dueño.
 */
public record RegistroRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "debe tener máximo 100 caracteres")
        String salonNombre,

        @NotBlank(message = "es obligatorio")
        @Size(max = 60, message = "debe tener máximo 60 caracteres")
        String ciudad,

        @NotBlank(message = "es obligatorio")
        @Size(max = 150, message = "debe tener máximo 150 caracteres")
        String direccion,

        @NotBlank(message = "es obligatorio")
        @Size(max = 30, message = "debe tener máximo 30 caracteres")
        String telefono,

        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "debe tener máximo 100 caracteres")
        String nombre,

        @NotBlank(message = "es obligatorio")
        @Email(message = "debe tener formato válido")
        @Size(max = 150, message = "debe tener máximo 150 caracteres")
        String email,

        @NotBlank(message = "es obligatorio")
        @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres")
        String password
) {
}
