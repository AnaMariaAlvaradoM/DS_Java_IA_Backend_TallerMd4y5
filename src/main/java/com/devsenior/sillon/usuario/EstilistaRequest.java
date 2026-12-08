package com.devsenior.sillon.usuario;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EstilistaRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "no debe superar 100 caracteres")
        String nombre,

        @NotBlank(message = "es obligatorio")
        @Email(message = "debe tener un formato válido")
        @Size(max = 150, message = "no debe superar 150 caracteres")
        String email,

        @NotBlank(message = "es obligatorio")
        @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres")
        String password,

        @NotEmpty(message = "debe incluir al menos un servicio")
        List<@NotNull(message = "no debe ser nulo") Long> servicioIds) {
}
