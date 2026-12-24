package com.devsenior.sillon.servicio;

import com.devsenior.sillon.servicio.dto.ServicioResponse;
import org.springframework.stereotype.Component;

/**
 * Mapper propio para convertir entidades {@link Servicio} a DTOs de respuesta.
 */
@Component
public class ServicioMapper {

    public ServicioResponse aRespuesta(Servicio servicio) {
        return new ServicioResponse(
                servicio.getId(),
                servicio.getNombre(),
                servicio.getDescripcion(),
                servicio.getDuracionMinutos(),
                servicio.getPrecio(),
                servicio.isActivo()
        );
    }
}
