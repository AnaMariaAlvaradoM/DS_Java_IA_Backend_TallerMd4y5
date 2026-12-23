package com.devsenior.sillon.chat.dto;

import com.devsenior.sillon.chat.EstadoSolicitud;
import com.devsenior.sillon.chat.MotivoSolicitud;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/**
 * Representación de una solicitud de contacto escalada por el chatbot.
 */
public record SolicitudContactoResponse(
        Long id,
        String clienteNombre,
        String clienteContacto,
        String mensajes,
        MotivoSolicitud motivo,
        EstadoSolicitud estado,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime fechaCreacion
) {
}
