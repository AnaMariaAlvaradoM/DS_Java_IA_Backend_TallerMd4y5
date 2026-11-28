package com.devsenior.sillon.compartido;

import java.time.LocalDateTime;

/**
 * Formato único de error de la API: todos los errores (incluidos 401 y 403) responden con estos cuatro campos.
 */
public record ErrorRespuesta(int codigo, String error, String mensaje, LocalDateTime fecha) {
}
