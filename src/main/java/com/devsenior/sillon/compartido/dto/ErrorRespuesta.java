package com.devsenior.sillon.compartido.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/**
 * Formato único de respuesta para errores HTTP de la API.
 */
public record ErrorRespuesta(
        int codigo,
        String error,
        String mensaje,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime fecha
) {
}
