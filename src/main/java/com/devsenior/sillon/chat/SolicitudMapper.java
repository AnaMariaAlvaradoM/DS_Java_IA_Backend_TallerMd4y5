package com.devsenior.sillon.chat;

import org.springframework.stereotype.Component;

@Component
public class SolicitudMapper {

    public SolicitudContactoRespuesta aRespuesta(SolicitudContacto s) {
        return new SolicitudContactoRespuesta(
                s.getId(),
                s.getClienteNombre(),
                s.getClienteContacto(),
                s.getMensajes(),
                s.getMotivo(),
                s.getEstado(),
                s.getFechaCreacion()
        );
    }
}
