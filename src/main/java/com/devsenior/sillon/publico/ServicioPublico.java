package com.devsenior.sillon.publico;

import com.devsenior.sillon.servicio.Servicio;

public record ServicioPublico(Long id, String nombre, String descripcion, int duracionMinutos, int precio) {

    static ServicioPublico de(Servicio servicio) {
        return new ServicioPublico(servicio.getId(), servicio.getNombre(), servicio.getDescripcion(),
                servicio.getDuracionMinutos(), servicio.getPrecio());
    }
}
