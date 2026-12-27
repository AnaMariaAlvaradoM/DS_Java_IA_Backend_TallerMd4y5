package com.devsenior.sillon.servicio;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Sirve para crear y para editar. Si no llega "activo", queda en true. */
public record ServicioPeticion(
        @NotBlank @Size(max = 80) String nombre,
        @Size(max = 300) String descripcion,
        @NotNull @Min(15) @Max(480) Integer duracionMinutos,
        @NotNull @Positive Integer precio,
        Boolean activo) {

    public ServicioPeticion {
        activo = activo == null ? Boolean.TRUE : activo;
    }
}
