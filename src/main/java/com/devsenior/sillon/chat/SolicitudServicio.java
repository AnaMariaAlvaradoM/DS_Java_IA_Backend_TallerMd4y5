package com.devsenior.sillon.chat;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.ia.RolMensaje;
import com.devsenior.sillon.salon.SalonRepository;

/** Solicitudes de contacto que deja el chatbot para que las atienda una persona. */
@Service
public class SolicitudServicio {

    private final SolicitudContactoRepository solicitudContactoRepository;
    private final SalonRepository salonRepository;
    private final Clock reloj;

    public SolicitudServicio(SolicitudContactoRepository solicitudContactoRepository,
            SalonRepository salonRepository, Clock reloj) {
        this.solicitudContactoRepository = solicitudContactoRepository;
        this.salonRepository = salonRepository;
        this.reloj = reloj;
    }

    /** Guarda los mensajes del cliente, no los del asistente, y devuelve el id de la solicitud. */
    @Transactional
    public Long crear(Long salonId, ChatPeticion peticion, MotivoSolicitud motivo) {
        String mensajes = peticion.historial().stream()
                .filter(turno -> turno.rol() == RolMensaje.CLIENTE)
                .map(turno -> turno.texto().strip())
                .collect(Collectors.joining("\n"));
        SolicitudContacto solicitud = new SolicitudContacto(salonRepository.getReferenceById(salonId),
                peticion.clienteNombre().strip(), peticion.clienteContacto().strip(), recortar(mensajes), motivo,
                LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MICROS));
        return solicitudContactoRepository.save(solicitud).getId();
    }

    /** Las más recientes primero. */
    @Transactional(readOnly = true)
    public List<SolicitudRespuesta> listar(Long salonId) {
        return solicitudContactoRepository.findBySalonIdOrderByFechaCreacionDescIdDesc(salonId).stream()
                .map(SolicitudRespuesta::de)
                .toList();
    }

    @Transactional
    public SolicitudRespuesta atender(Long salonId, Long solicitudId) {
        SolicitudContacto solicitud = solicitudContactoRepository.findByIdAndSalonId(solicitudId, salonId)
                .orElseThrow(() -> new NoEncontradoException("La solicitud no existe"));
        if (solicitud.getEstado() == EstadoSolicitud.ATENDIDA) {
            throw new ReglaNegocioException("La solicitud ya estaba atendida");
        }
        solicitud.marcarAtendida();
        return SolicitudRespuesta.de(solicitud);
    }

    /** Si no caben todos, se conserva el final: ahí está el mensaje que causó la solicitud. */
    private static String recortar(String mensajes) {
        int sobran = mensajes.length() - SolicitudContacto.MAXIMO_MENSAJES;
        return sobran <= 0 ? mensajes : mensajes.substring(sobran);
    }
}
