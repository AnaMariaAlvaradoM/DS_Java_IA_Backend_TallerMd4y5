package com.devsenior.salon.servicios.mapper;

import com.devsenior.salon.servicios.dto.ServicioResponse;
import com.devsenior.salon.servicios.model.Servicio;

public class ServicoMapper {

    private ServicoMapper() {
    }

    public static ServicioResponse toResponse(Servicio servicio) {

        ServicioResponse response = new ServicioResponse();

        response.setId(servicio.getId());
        response.setNombre(servicio.getNombre());
        response.setDescripcion(servicio.getDescripcion());
        response.setPrecio(servicio.getPrecio());
        response.setDuracionMinutos(servicio.getDuracionMinutos());
        response.setActivo(servicio.getActivo());

        return response;
    }
}