package com.devsenior.sillon.servicio;

import org.springframework.stereotype.Component;

@Component
public class ServicioMapper {

    public ServicioResponse toResponse(Servicio servicio) {
        return new ServicioResponse(servicio.getId(), servicio.getNombre(), servicio.getDescripcion(),
                servicio.getDuracionMinutos(), servicio.getPrecio(), servicio.isActivo());
    }
}
