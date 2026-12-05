package com.devsenior.sillon.chat.service;

import com.devsenior.sillon.chat.dto.RespuestaSolicitudContacto;
import com.devsenior.sillon.chat.model.EstadoSolicitudContacto;
import com.devsenior.sillon.chat.model.SolicitudContacto;
import com.devsenior.sillon.chat.repository.SolicitudContactoRepository;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Gestiona la consulta y atención de solicitudes de contacto generadas por el chatbot.
 */
@Service
@Transactional(readOnly = true)
public class SolicitudContactoService {

    private final SolicitudContactoRepository solicitudContactoRepository;

    public SolicitudContactoService(SolicitudContactoRepository solicitudContactoRepository) {
        this.solicitudContactoRepository = solicitudContactoRepository;
    }

    /**
     * Lista las solicitudes de contacto del salón ordenadas de más recientes a más antiguas.
     */
    public List<RespuestaSolicitudContacto> listarPorSalon(Long salonId) {
        return solicitudContactoRepository.findBySalonIdOrderByFechaCreacionDesc(salonId).stream()
                .map(RespuestaSolicitudContacto::de)
                .toList();
    }

    /**
     * Marca una solicitud del salón como atendida; responde 404 si es de otro salón y 409 si ya estaba atendida.
     */
    @Transactional
    public RespuestaSolicitudContacto marcarAtendida(Long salonId, Long solicitudId) {
        SolicitudContacto solicitud = solicitudContactoRepository.findByIdAndSalonId(solicitudId, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud de contacto no encontrada."));

        if (solicitud.getEstado() == EstadoSolicitudContacto.ATENDIDA) {
            throw new ReglaDeNegocioException("La solicitud de contacto ya fue marcada como atendida.");
        }

        solicitud.setEstado(EstadoSolicitudContacto.ATENDIDA);
        SolicitudContacto actualizada = solicitudContactoRepository.save(solicitud);
        return RespuestaSolicitudContacto.de(actualizada);
    }
}
