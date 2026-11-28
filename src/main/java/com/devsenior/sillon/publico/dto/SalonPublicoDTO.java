package com.devsenior.sillon.publico.dto;

import java.util.List;

/**
 * Lo que ve el cliente final sin iniciar sesión. Nunca incluye correos ni contraseñas.
 */
public record SalonPublicoDTO(
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        String horario,
        List<ServicioPublicoDTO> servicios,
        List<EstilistaPublicoDTO> estilistas
) {

    public record ServicioPublicoDTO(Long id, String nombre, String descripcion, int duracionMinutos, int precio) {
    }

    public record EstilistaPublicoDTO(Long id, String nombre, List<Long> servicioIds) {
    }
}
