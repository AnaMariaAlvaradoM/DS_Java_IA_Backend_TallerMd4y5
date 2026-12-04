package com.devsenior.sillon.compartido.excepciones;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

// Un record es util para representar un objeto de transferencia de datos inmutable

public record ErrorResponse(
        int codigo,
        String error,
        String mensaje,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime fecha
) {
}