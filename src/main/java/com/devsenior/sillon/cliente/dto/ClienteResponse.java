package com.devsenior.sillon.cliente.dto;

/**
 * Datos de solo lectura de un cliente del salón.
 */
public record ClienteResponse(
        Long id,
        String nombre,
        String telefono
) {
}
