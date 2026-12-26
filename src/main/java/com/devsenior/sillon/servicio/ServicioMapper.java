package com.devsenior.sillon.servicio;

import com.devsenior.sillon.salon.Salon;

/** Convierte entre la entidad y sus DTOs. */
final class ServicioMapper {

    private ServicioMapper() {
    }

    static Servicio aEntidad(ServicioPeticion peticion, Salon salon) {
        return new Servicio(peticion.nombre().strip(), peticion.descripcion(), peticion.duracionMinutos(),
                peticion.precio(), peticion.activo(), salon);
    }

    static void actualizar(Servicio servicio, ServicioPeticion peticion) {
        servicio.setNombre(peticion.nombre().strip());
        servicio.setDescripcion(peticion.descripcion());
        servicio.setDuracionMinutos(peticion.duracionMinutos());
        servicio.setPrecio(peticion.precio());
        servicio.setActivo(peticion.activo());
    }

    static ServicioRespuesta aRespuesta(Servicio servicio) {
        return new ServicioRespuesta(servicio.getId(), servicio.getNombre(), servicio.getDescripcion(),
                servicio.getDuracionMinutos(), servicio.getPrecio(), servicio.isActivo());
    }
}
