package com.devsenior.sillon.chat;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@Service
public class SolicitudService {

    private static final int MAX_MENSAJES = 2000;

    private final SolicitudContactoRepository solicitudRepository;
    private final SalonRepository salonRepository;
    private final Clock reloj;

    public SolicitudService(SolicitudContactoRepository solicitudRepository,
                            SalonRepository salonRepository,
                            Clock reloj) {
        this.solicitudRepository = solicitudRepository;
        this.salonRepository = salonRepository;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<SolicitudResponse> listar(Long salonId) {
        return solicitudRepository.findBySalonIdOrderByFechaCreacionDescIdDesc(salonId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SolicitudResponse marcarAtendida(Long salonId, Long solicitudId) {
        SolicitudContacto solicitud = solicitudRepository.findByIdAndSalonId(solicitudId, salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró la solicitud"));

        if (solicitud.getEstado() == EstadoSolicitud.ATENDIDA) {
            throw new ReglaNegocioException("La solicitud ya fue atendida");
        }

        solicitud.setEstado(EstadoSolicitud.ATENDIDA);
        return toResponse(solicitudRepository.saveAndFlush(solicitud));
    }

    @Transactional
    public Long crear(Long salonId, String clienteNombre, String clienteContacto,
                      String mensajes, MotivoSolicitud motivo) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));

        SolicitudContacto solicitud = new SolicitudContacto(
                salon,
                recortar(clienteNombre, 100),
                recortar(clienteContacto, 120),
                recortar(mensajes, MAX_MENSAJES),
                motivo,
                EstadoSolicitud.PENDIENTE,
                LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS));

        return solicitudRepository.saveAndFlush(solicitud).getId();
    }

    private SolicitudResponse toResponse(SolicitudContacto solicitud) {
        return new SolicitudResponse(
                solicitud.getId(),
                solicitud.getClienteNombre(),
                solicitud.getClienteContacto(),
                solicitud.getMensajes(),
                solicitud.getMotivo(),
                solicitud.getEstado(),
                solicitud.getFechaCreacion());
    }

    private String recortar(String texto, int maximo) {
        String limpio = texto == null ? "" : texto.strip();
        return limpio.length() <= maximo ? limpio : limpio.substring(0, maximo);
    }
}
