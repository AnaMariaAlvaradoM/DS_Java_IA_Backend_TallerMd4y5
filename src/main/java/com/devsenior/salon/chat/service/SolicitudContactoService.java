package com.devsenior.salon.chat.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.salon.chat.model.EstadoSolicitud;
import com.devsenior.salon.chat.model.MotivoSolicitud;
import com.devsenior.salon.chat.model.SolicitudContacto;
import com.devsenior.salon.chat.repository.SolicitudContactoRepository;
import com.devsenior.salon.common.exeption.ResourceNotFoundException;
import com.devsenior.salon.salon.model.Salon;

@Service
public class SolicitudContactoService {

    private final SolicitudContactoRepository solicitudContactoRepository;

    public SolicitudContactoService(
            SolicitudContactoRepository solicitudContactoRepository) {
        this.solicitudContactoRepository = solicitudContactoRepository;
    }

    @Transactional
    public SolicitudContacto crear(
            Salon salon,
            String clienteNombre,
            String clienteContacto,
            String mensajes,
            MotivoSolicitud motivo) {

        if (mensajes == null || mensajes.isBlank()) {
            throw new IllegalArgumentException(
                    "Los mensajes de la solicitud son obligatorios");
        }

        String mensajesLimitados = mensajes.length() > 2000
                ? mensajes.substring(0, 2000)
                : mensajes;

        SolicitudContacto solicitud = new SolicitudContacto();
        solicitud.setSalon(salon);
        solicitud.setClienteNombre(clienteNombre);
        solicitud.setClienteContacto(clienteContacto);
        solicitud.setMensajes(mensajesLimitados);
        solicitud.setMotivo(motivo);
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);

        return solicitudContactoRepository.save(solicitud);
    }

    @Transactional(readOnly = true)
    public List<SolicitudContacto> listarPorSalon(Long salonId) {
        return solicitudContactoRepository
                .findAllBySalonIdOrderByFechaCreacionDesc(salonId);
    }

    @Transactional
    public SolicitudContacto marcarAtendida(
            Long solicitudId,
            Long salonId) {

        SolicitudContacto solicitud = solicitudContactoRepository
                .findByIdAndSalonId(solicitudId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Solicitud de contacto no encontrada"));

        if (solicitud.getEstado() == EstadoSolicitud.ATENDIDA) {
            throw new IllegalStateException(
                    "La solicitud de contacto ya estaba atendida");
        }

        solicitud.setEstado(EstadoSolicitud.ATENDIDA);

        return solicitudContactoRepository.save(solicitud);
    }
}