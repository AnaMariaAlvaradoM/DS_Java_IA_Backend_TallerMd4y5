package com.devsenior.sillon.publico.dto;

import java.util.List;

/**
 * Catálogo público de un salón identificado por su slug.
 */
public record CatalogoPublicoResponse(
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        String horario,
        List<ServicioPublicoDto> servicios,
        List<EstilistaPublicoDto> estilistas
) {
}
