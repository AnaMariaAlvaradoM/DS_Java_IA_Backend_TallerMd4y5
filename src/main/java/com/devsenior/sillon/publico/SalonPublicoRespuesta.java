package com.devsenior.sillon.publico;

import java.util.List;

import com.devsenior.sillon.servicio.ServicioRespuesta;

public record SalonPublicoRespuesta(
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        String horario,
        List<ServicioRespuesta> servicios,
        List<EstilistaPublico> estilistas) {

    public record EstilistaPublico(Long id, String nombre, List<Long> servicioIds) {
    }
}
