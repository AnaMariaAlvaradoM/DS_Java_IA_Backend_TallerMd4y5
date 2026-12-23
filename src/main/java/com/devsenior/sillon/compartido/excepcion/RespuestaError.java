package com.devsenior.sillon.compartido.excepcion;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public record RespuestaError(
        int codigo,
        String error,
        String mensaje,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime fecha) {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");

    public static RespuestaError de(HttpStatus estado, String mensaje) {
        return de(estado, mensaje, Clock.system(ZONA_BOGOTA));
    }

    public static RespuestaError de(HttpStatus estado, String mensaje, Clock reloj) {
        return new RespuestaError(
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS));
    }
}
