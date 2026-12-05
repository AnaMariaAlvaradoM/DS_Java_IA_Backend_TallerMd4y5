package com.devsenior.sillon.servicio.mapper;

import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.servicio.dto.RespuestaServicio;
import com.devsenior.sillon.servicio.dto.SolicitudServicio;
import com.devsenior.sillon.servicio.model.Servicio;
import org.springframework.stereotype.Component;

/**
 * Conversor entre DTOs y la entidad {@link Servicio}.
 */
@Component
public class ServicioMapper {

    public Servicio aEntidad(SolicitudServicio solicitud, Salon salon) {
        Servicio servicio = new Servicio();
        servicio.setSalon(salon);
        aplicarDatos(servicio, solicitud);
        return servicio;
    }

    public void actualizarEntidad(Servicio servicio, SolicitudServicio solicitud) {
        aplicarDatos(servicio, solicitud);
    }

    public RespuestaServicio aRespuesta(Servicio servicio) {
        return new RespuestaServicio(
                servicio.getId(),
                servicio.getNombre(),
                servicio.getDescripcion(),
                servicio.getDuracionMinutos(),
                servicio.getPrecio(),
                servicio.isActivo()
        );
    }

    private void aplicarDatos(Servicio servicio, SolicitudServicio solicitud) {
        servicio.setNombre(solicitud.nombre().trim());
        servicio.setDescripcion(solicitud.descripcion() != null ? solicitud.descripcion().trim() : null);
        servicio.setDuracionMinutos(solicitud.duracionMinutos());
        servicio.setPrecio(solicitud.precio());
        servicio.setActivo(solicitud.activo() != null ? solicitud.activo() : true);
    }
}
