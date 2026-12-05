package com.devsenior.sillon.chat.dto;

import com.devsenior.sillon.chat.model.EstadoSolicitudContacto;
import com.devsenior.sillon.chat.model.MotivoEscalamiento;
import com.devsenior.sillon.chat.model.SolicitudContacto;

import java.time.LocalDateTime;

/**
 * Datos de una solicitud de contacto expuestos al dueño del salón.
 */
public record RespuestaSolicitudContacto(
        Long id,
        String clienteNombre,
        String clienteContacto,
        String mensajes,
        MotivoEscalamiento motivo,
        EstadoSolicitudContacto estado,
        LocalDateTime fechaCreacion
) {
    public static RespuestaSolicitudContacto de(SolicitudContacto solicitud) {
        return new RespuestaSolicitudContacto(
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
