package com.devsenior.salon.common.exeption;

import java.time.LocalDateTime;

public record RespuestaError(
        int codigo,
        String error,
        String mensaje,
        LocalDateTime fecha
) {
}