package com.devsenior.sillon.compartido.excepciones;

import java.time.LocalDateTime;

// Un record es util para representar un objeto de transferencia de datos inmutable

public record ErrorResponse(
        int codigo,
        String error,
        String mensaje,
        LocalDateTime fecha
) {
}