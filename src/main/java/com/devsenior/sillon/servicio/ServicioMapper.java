package com.devsenior.sillon.servicio;

import org.springframework.stereotype.Component;

@Component
public class ServicioMapper {

    public ServicioRespuesta aRespuesta(Servicio s) {
        return new ServicioRespuesta(s.getId(), s.getNombre(), s.getDescripcion(), s.getDuracionMinutos(),
                s.getPrecio(), s.isActivo());
    }

    public void copiar(ServicioSolicitud origen, Servicio destino) {
        destino.setNombre(origen.nombre().trim());
        destino.setDescripcion(origen.descripcion() == null ? null : origen.descripcion().trim());
        destino.setDuracionMinutos(origen.duracionMinutos());
        destino.setPrecio(origen.precio());
        destino.setActivo(origen.activo() == null || origen.activo());
    }
}
