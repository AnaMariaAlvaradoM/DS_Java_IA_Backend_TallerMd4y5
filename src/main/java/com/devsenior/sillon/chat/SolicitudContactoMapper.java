package com.devsenior.sillon.chat;

import com.devsenior.sillon.chat.dto.SolicitudContactoResponse;
import org.springframework.stereotype.Component;

/**
 * Mapper propio para convertir entidades {@link SolicitudContacto} a DTOs de respuesta.
 */
@Component
public class SolicitudContactoMapper {

    public SolicitudContactoResponse aRespuesta(SolicitudContacto solicitud) {
        return new SolicitudContactoResponse(
                solicitud.getId(),
                solicitud.getClienteNombre(),
                solicitud.getClienteContacto(),
                solicitud.getMensajes(),
                solicitud.getMotivo(),
                solicitud.getEstado(),
                solicitud.getFechaCreacion()
        );
    }
}
