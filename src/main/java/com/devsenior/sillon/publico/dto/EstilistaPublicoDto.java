package com.devsenior.sillon.publico.dto;

import java.util.List;

/**
 * Datos públicos de un estilista activo sin exponer información sensible como correo o contraseña.
 */
public record EstilistaPublicoDto(
        Long id,
        String nombre,
        List<Long> servicioIds
) {
}
