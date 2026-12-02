package com.devsenior.sillon.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "no debe superar 100 caracteres")
        String salonNombre,

        @NotBlank(message = "es obligatorio")
        @Size(max = 60, message = "no debe superar 60 caracteres")
        String ciudad,

        @NotBlank(message = "es obligatorio")
        @Size(max = 150, message = "no debe superar 150 caracteres")
        String direccion,

        @NotBlank(message = "es obligatorio")
        @Size(max = 30, message = "no debe superar 30 caracteres")
        String telefono,

        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "no debe superar 100 caracteres")
        String nombre,

        @NotBlank(message = "es obligatorio")
        @Email(message = "debe tener un formato válido")
        @Size(max = 150, message = "no debe superar 150 caracteres")
        String email,

        @NotBlank(message = "es obligatorio")
        @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres")
        String password
) {
}
