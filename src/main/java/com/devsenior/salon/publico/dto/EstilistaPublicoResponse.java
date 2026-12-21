package com.devsenior.salon.publico.dto;

import java.util.List;

public record EstilistaPublicoResponse(
        Long id,
        String nombre,
        List<Long> servicioIds
) {
}