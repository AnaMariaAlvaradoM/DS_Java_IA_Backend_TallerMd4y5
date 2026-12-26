package com.devsenior.sillon.compartido;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.http.HttpStatus;

/** Formato único de todos los errores de la API. */
public record ErrorRespuesta(int codigo, String error, String mensaje, LocalDateTime fecha) {

    public static ErrorRespuesta de(HttpStatus estado, String mensaje, Clock reloj) {
        LocalDateTime fecha = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        return new ErrorRespuesta(estado.value(), estado.getReasonPhrase(), mensaje, fecha);
    }
}
