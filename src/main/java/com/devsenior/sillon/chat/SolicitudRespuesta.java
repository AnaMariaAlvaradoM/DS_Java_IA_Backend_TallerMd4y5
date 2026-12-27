package com.devsenior.sillon.chat;

import java.time.LocalDateTime;

public record SolicitudRespuesta(Long id, String clienteNombre, String clienteContacto, String mensajes,
        MotivoSolicitud motivo, EstadoSolicitud estado, LocalDateTime fechaCreacion) {

    static SolicitudRespuesta de(SolicitudContacto solicitud) {
        return new SolicitudRespuesta(solicitud.getId(), solicitud.getClienteNombre(),
                solicitud.getClienteContacto(), solicitud.getMensajes(), solicitud.getMotivo(),
                solicitud.getEstado(), solicitud.getFechaCreacion());
    }
}
