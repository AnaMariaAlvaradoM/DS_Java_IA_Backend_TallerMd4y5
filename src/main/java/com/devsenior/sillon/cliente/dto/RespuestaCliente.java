package com.devsenior.sillon.cliente.dto;

/**
 * Representación de solo lectura de un cliente perteneciente a un salón.
 */
public record RespuestaCliente(
        Long id,
        String nombre,
        String telefono
) {
}
