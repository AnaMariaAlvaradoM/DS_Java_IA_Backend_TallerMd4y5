package com.devsenior.salon.chat.dto;

import java.time.LocalDateTime;

import com.devsenior.salon.chat.model.EstadoSolicitud;
import com.devsenior.salon.chat.model.MotivoSolicitud;

public record SolicitudContactoResponse(
        Long id,
        String clienteNombre,
        String clienteContacto,
        String mensajes,
        MotivoSolicitud motivo,
        EstadoSolicitud estado,
        LocalDateTime fechaCreacion) {
}