package com.devsenior.sillon.servicio.dto;

import jakarta.validation.constraints.*;

public record ServicioRequest(

        @NotBlank
        @Size(max = 80)
        String nombre,

        @Size(max = 300)
        String descripcion,

        @NotNull
        @Min(15)
        @Max(480)
        Integer duracionMinutos,

        @NotNull
        @Positive
        Integer precio,

        Boolean activo

) {
}