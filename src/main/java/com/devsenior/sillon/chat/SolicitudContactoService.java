package com.devsenior.sillon.chat;

import com.devsenior.sillon.chat.dto.SolicitudContactoResponse;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestión de solicitudes de contacto generadas por el chatbot para cada salón.
 */
@Service
public class SolicitudContactoService {

    private static final int MAX_CARACTERES_MENSAJES = 2000;

    private final SolicitudContactoRepository solicitudContactoRepository;
    private final SalonRepository salonRepository;
    private final SolicitudContactoMapper solicitudContactoMapper;
    private final Clock clock;

    public SolicitudContactoService(
            SolicitudContactoRepository solicitudContactoRepository,
            SalonRepository salonRepository,
            SolicitudContactoMapper solicitudContactoMapper,
            Clock clock
    ) {
        this.solicitudContactoRepository = solicitudContactoRepository;
        this.salonRepository = salonRepository;
        this.solicitudContactoMapper = solicitudContactoMapper;
        this.clock = clock;
    }

    @Transactional
    public SolicitudContactoResponse crear(
            Long salonId,
            String clienteNombre,
            String clienteContacto,
            String mensajesCliente,
            MotivoSolicitud motivo
    ) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        String mensajesRecortados = recortarMensajes(mensajesCliente);

        SolicitudContacto solicitud = new SolicitudContacto();
        solicitud.setSalon(salon);
        solicitud.setClienteNombre(clienteNombre.trim());
        solicitud.setClienteContacto(clienteContacto.trim());
        solicitud.setMensajes(mensajesRecortados);
        solicitud.setMotivo(motivo);
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        solicitud.setFechaCreacion(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));

        SolicitudContacto guardada = solicitudContactoRepository.save(solicitud);
        return solicitudContactoMapper.aRespuesta(guardada);
    }

    @Transactional(readOnly = true)
    public List<SolicitudContactoResponse> listarPorSalon(Long salonId) {
        return solicitudContactoRepository.findBySalonIdOrderByFechaCreacionDescIdDesc(salonId).stream()
                .map(solicitudContactoMapper::aRespuesta)
                .toList();
    }

    @Transactional
    public SolicitudContactoResponse marcarAtendida(Long salonId, Long solicitudId) {
        SolicitudContacto solicitud = solicitudContactoRepository.findByIdAndSalonId(solicitudId, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud no encontrada"));

        if (solicitud.getEstado() == EstadoSolicitud.ATENDIDA) {
            throw new ConflictoException("La solicitud ya fue marcada como atendida");
        }

        solicitud.setEstado(EstadoSolicitud.ATENDIDA);
        SolicitudContacto actualizada = solicitudContactoRepository.save(solicitud);
        return solicitudContactoMapper.aRespuesta(actualizada);
    }

    private String recortarMensajes(String mensajesCliente) {
        if (mensajesCliente == null || mensajesCliente.isBlank()) {
            return "Conversación de chat con el cliente.";
        }
        String limpio = mensajesCliente.trim();
        return limpio.length() > MAX_CARACTERES_MENSAJES
                ? limpio.substring(0, MAX_CARACTERES_MENSAJES)
                : limpio;
    }
}
