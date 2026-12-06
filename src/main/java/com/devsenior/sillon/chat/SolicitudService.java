package com.devsenior.sillon.chat;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.chat.dto.SolicitudDTO;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.SalonRepository;

@Service
public class SolicitudService {

    static final int MAXIMO_MENSAJES = 2000;

    private final SolicitudContactoRepository solicitudRepository;
    private final SalonRepository salonRepository;
    private final Clock clock;

    public SolicitudService(SolicitudContactoRepository solicitudRepository, SalonRepository salonRepository,
                            Clock clock) {
        this.solicitudRepository = solicitudRepository;
        this.salonRepository = salonRepository;
        this.clock = clock;
    }

    @Transactional
    public SolicitudDTO crear(Long salonId, String clienteNombre, String clienteContacto, String mensajes,
                              MotivoSolicitud motivo) {
        SolicitudContacto solicitud = new SolicitudContacto();
        solicitud.setSalon(salonRepository.getReferenceById(salonId));
        solicitud.setClienteNombre(clienteNombre.trim());
        solicitud.setClienteContacto(clienteContacto.trim());
        solicitud.setMensajes(mensajes.length() > MAXIMO_MENSAJES ? mensajes.substring(0, MAXIMO_MENSAJES) : mensajes);
        solicitud.setMotivo(motivo);
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        solicitud.setFechaCreacion(LocalDateTime.now(clock));
        return aDTO(solicitudRepository.save(solicitud));
    }

    /**
     * Las más recientes primero.
     */
    @Transactional(readOnly = true)
    public List<SolicitudDTO> listar(Long salonId) {
        return solicitudRepository.findBySalonIdOrderByFechaCreacionDescIdDesc(salonId).stream().map(this::aDTO).toList();
    }

    @Transactional
    public SolicitudDTO marcarAtendida(Long salonId, Long id) {
        SolicitudContacto solicitud = solicitudRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La solicitud no existe"));
        if (solicitud.getEstado() == EstadoSolicitud.ATENDIDA) {
            throw new ReglaNegocioException("La solicitud ya estaba atendida");
        }
        solicitud.setEstado(EstadoSolicitud.ATENDIDA);
        return aDTO(solicitudRepository.save(solicitud));
    }

    private SolicitudDTO aDTO(SolicitudContacto solicitud) {
        return new SolicitudDTO(solicitud.getId(), solicitud.getClienteNombre(), solicitud.getClienteContacto(),
                solicitud.getMensajes(), solicitud.getMotivo(), solicitud.getEstado(), solicitud.getFechaCreacion());
    }
}
