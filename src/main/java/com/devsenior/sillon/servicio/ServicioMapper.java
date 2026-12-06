package com.devsenior.sillon.servicio;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.servicio.dto.ServicioDTO;
import com.devsenior.sillon.servicio.dto.ServicioRequest;

@Component
public class ServicioMapper {

    public ServicioDTO aDTO(Servicio servicio) {
        return new ServicioDTO(servicio.getId(), servicio.getNombre(), servicio.getDescripcion(),
                servicio.getDuracionMinutos(), servicio.getPrecio(), servicio.isActivo());
    }

    /**
     * Copia los datos del request sobre la entidad. Si activo no llega, el servicio queda activo.
     */
    public void copiar(ServicioRequest request, Servicio servicio) {
        servicio.setNombre(request.nombre().trim());
        servicio.setDescripcion(request.descripcion() == null ? null : request.descripcion().trim());
        servicio.setDuracionMinutos(request.duracionMinutos());
        servicio.setPrecio(request.precio());
        servicio.setActivo(request.activo() == null || request.activo());
    }
}
