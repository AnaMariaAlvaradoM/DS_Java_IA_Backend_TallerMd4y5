package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.CitaResponse;
import org.springframework.stereotype.Component;

/**
 * Mapper propio para convertir entidades {@link Cita} a DTOs de respuesta.
 */
@Component
public class CitaMapper {

    public CitaResponse aRespuesta(Cita cita) {
        return new CitaResponse(
                cita.getId(),
                cita.getInicio(),
                cita.getFin(),
                cita.getEstado(),
                cita.getOrigen(),
                cita.getPrecio(),
                cita.getServicio().getId(),
                cita.getServicio().getNombre(),
                cita.getEstilista().getId(),
                cita.getEstilista().getNombre(),
                cita.getCliente().getNombre(),
                cita.getCliente().getTelefono(),
                cita.getNota(),
                cita.getFechaCreacion(),
                cita.getFechaActualizacion()
        );
    }
}
