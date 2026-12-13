package com.devsenior.sillon.chat;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.SalonRepositorio;

@Service
public class GestionSolicitudes {

    private final SolicitudRepositorio solicitudes;
    private final SalonRepositorio salones;

    public GestionSolicitudes(SolicitudRepositorio solicitudes, SalonRepositorio salones) {
        this.solicitudes = solicitudes;
        this.salones = salones;
    }

    @Transactional
    public Long crear(Long salonId, String nombre, String contacto, String mensajes, MotivoSolicitud motivo) {
        SolicitudContacto s = new SolicitudContacto();
        s.setSalon(salones.getReferenceById(salonId));
        s.setClienteNombre(nombre.trim());
        s.setClienteContacto(contacto == null || contacto.isBlank() ? null : contacto.trim());
        s.setMensajes(mensajes);
        s.setMotivo(motivo);
        s.setEstado(EstadoSolicitud.PENDIENTE);
        return solicitudes.save(s).getId();
    }

    @Transactional(readOnly = true)
    public List<SolicitudRespuesta> listar(Long salonId) {
        return solicitudes.findBySalonIdOrderByFechaCreacionDescIdDesc(salonId).stream()
                .map(SolicitudRespuesta::de).toList();
    }

    @Transactional
    public SolicitudRespuesta marcarAtendida(Long salonId, Long id) {
        SolicitudContacto s = solicitudes.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud no encontrada"));
        if (s.getEstado() == EstadoSolicitud.ATENDIDA) {
            throw new ReglaNegocioException("La solicitud ya estaba atendida");
        }
        s.setEstado(EstadoSolicitud.ATENDIDA);
        return SolicitudRespuesta.de(solicitudes.save(s));
    }
}