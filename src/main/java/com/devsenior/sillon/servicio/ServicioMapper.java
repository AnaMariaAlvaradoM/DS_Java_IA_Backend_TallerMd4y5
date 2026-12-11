package com.devsenior.sillon.servicio;

import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.servicio.dto.ServicioRequest;
import com.devsenior.sillon.servicio.dto.ServicioResponse;
import org.springframework.stereotype.Component;

@Component
public class ServicioMapper {

    public ServicioResponse toResponse(Servicio servicio) {

        return new ServicioResponse(
                servicio.getId(),
                servicio.getNombre(),
                servicio.getDescripcion(),
                servicio.getDuracionMinutos(),
                servicio.getPrecio(),
                servicio.isActivo()
        );
    }

    public Servicio toEntity(ServicioRequest request, Salon salon) {

        return new Servicio(
                request.nombre(),
                request.descripcion(),
                request.duracionMinutos(),
                request.precio(),
                request.activo() == null || request.activo(),
                salon
        );
    }

    public void actualizarEntidad(Servicio servicio,
                                  ServicioRequest request) {

        servicio.setNombre(request.nombre());
        servicio.setDescripcion(request.descripcion());
        servicio.setDuracionMinutos(request.duracionMinutos());
        servicio.setPrecio(request.precio());
        servicio.setActivo(
                request.activo() == null || request.activo()
        );
    }
}
