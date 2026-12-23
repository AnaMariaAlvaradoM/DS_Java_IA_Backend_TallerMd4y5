package com.devsenior.salon.usuarios.dto;

import java.util.List;

public record EstilistaResponse(
        Long id,
        String nombre,
        String email,
        Boolean activo,
        List<String> servicios
) {
}