package com.devsenior.sillon.compartido;

import java.time.LocalDateTime;

/** Formato único de todos los errores de la API. */
public record ErrorRespuesta(int codigo, String error, String mensaje, LocalDateTime fecha) {
}
