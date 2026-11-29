package com.devsenior.sillon.chat;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;

@Service
public class SolicitudServicio {

    private final SolicitudContactoRepository solicitudRepository;
    private final SolicitudMapper solicitudMapper;

    public SolicitudServicio(SolicitudContactoRepository solicitudRepository, SolicitudMapper solicitudMapper) {
        this.solicitudRepository = solicitudRepository;
        this.solicitudMapper = solicitudMapper;
    }

    @Transactional(readOnly = true)
    public List<SolicitudContactoRespuesta> listarSolicitudes(Long salonId) {
        return solicitudRepository.findBySalonIdOrderByFechaCreacionDescIdDesc(salonId).stream()
                .map(solicitudMapper::aRespuesta)
                .toList();
    }

    @Transactional
    public SolicitudContactoRespuesta marcarAtendida(Long id, Long salonId) {
        SolicitudContacto solicitud = solicitudRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud no encontrada o pertenece a otro salón"));

        if (solicitud.getEstado() == EstadoSolicitud.ATENDIDA) {
            throw new ReglaNegocioException("La solicitud ya ha sido atendida previamente.");
        }

        solicitud.setEstado(EstadoSolicitud.ATENDIDA);
        SolicitudContacto guardada = solicitudRepository.save(solicitud);

        return solicitudMapper.aRespuesta(guardada);
    }
}
