package com.devsenior.salon.publico.dto;

import java.util.List;

public record CatalogoPublicoResponse(
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        String horario,
        List<ServicioPublicoResponse> servicios,
        List<EstilistaPublicoResponse> estilistas
) {
}