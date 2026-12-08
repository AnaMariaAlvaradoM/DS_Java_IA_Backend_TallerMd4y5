package com.devsenior.sillon.servicio;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ServicioRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 80, message = "no debe superar 80 caracteres")
        String nombre,

        @Size(max = 300, message = "no debe superar 300 caracteres")
        String descripcion,

        @NotNull(message = "es obligatorio")
        @Min(value = 15, message = "debe estar entre 15 y 480")
        @Max(value = 480, message = "debe estar entre 15 y 480")
        Integer duracionMinutos,

        @NotNull(message = "es obligatorio")
        @Positive(message = "debe ser mayor que 0")
        Integer precio,

        Boolean activo) {
}
