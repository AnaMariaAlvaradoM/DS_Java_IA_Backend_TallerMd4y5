package com.devsenior.sillon.servicio.service;

import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.servicio.dto.RespuestaServicio;
import com.devsenior.sillon.servicio.dto.SolicitudServicio;
import com.devsenior.sillon.servicio.mapper.ServicioMapper;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.servicio.repository.ServicioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Casos de uso para la gestión del catálogo de servicios de un salón.
 */
@Service
public class ServicioService {

    private final ServicioRepository servicioRepository;
    private final SalonRepository salonRepository;
    private final ServicioMapper servicioMapper;

    public ServicioService(
            ServicioRepository servicioRepository,
            SalonRepository salonRepository,
            ServicioMapper servicioMapper
    ) {
        this.servicioRepository = servicioRepository;
        this.salonRepository = salonRepository;
        this.servicioMapper = servicioMapper;
    }

    /**
     * Crea un nuevo servicio dentro del salón indicado.
     */
    @Transactional
    public RespuestaServicio crear(Long salonId, SolicitudServicio solicitud) {
        Salon salon = buscarSalonPorId(salonId);
        Servicio servicio = servicioMapper.aEntidad(solicitud, salon);
        Servicio guardado = servicioRepository.save(servicio);
        return servicioMapper.aRespuesta(guardado);
    }

    /**
     * Lista todos los servicios pertenecientes al salón indicado.
     */
    @Transactional(readOnly = true)
    public List<RespuestaServicio> listar(Long salonId) {
        if (salonId == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        return servicioRepository.findBySalonIdOrderByNombreAsc(salonId).stream()
                .map(servicioMapper::aRespuesta)
                .toList();
    }

    /**
     * Actualiza un servicio existente validando que pertenezca al salón indicado.
     */
    @Transactional
    public RespuestaServicio actualizar(Long salonId, Long id, SolicitudServicio solicitud) {
        Servicio servicio = buscarServicioPorIdYSalon(id, salonId);
        servicioMapper.actualizarEntidad(servicio, solicitud);
        Servicio actualizado = servicioRepository.save(servicio);
        return servicioMapper.aRespuesta(actualizado);
    }

    private Servicio buscarServicioPorIdYSalon(Long id, Long salonId) {
        if (id == null || salonId == null) {
            throw new RecursoNoEncontradoException("Servicio no encontrado.");
        }
        return servicioRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado."));
    }

    private Salon buscarSalonPorId(Long salonId) {
        if (salonId == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado."));
    }
}
