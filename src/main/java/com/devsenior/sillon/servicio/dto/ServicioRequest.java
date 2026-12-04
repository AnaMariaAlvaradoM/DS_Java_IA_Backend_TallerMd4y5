package com.devsenior.sillon.servicio.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ServicioRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 80, message = "debe tener máximo 80 caracteres")
        String nombre,

        @Size(max = 300, message = "debe tener máximo 300 caracteres")
        String descripcion,

        @NotNull(message = "es obligatoria")
        @Min(value = 15, message = "debe ser de al menos 15 minutos")
        @Max(value = 480, message = "debe ser de máximo 480 minutos")
        Integer duracionMinutos,

        @NotNull(message = "es obligatorio")
        @Positive(message = "debe ser un número entero de pesos mayor que cero")
        Integer precio,

        Boolean activo
) {
}
