package com.devsenior.sillon.servicio;

import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.dto.ServicioRequest;
import com.devsenior.sillon.servicio.dto.ServicioResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso para gestionar el catálogo de servicios de un salón.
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

    @Transactional
    public ServicioResponse crear(Long salonId, ServicioRequest request) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        Servicio servicio = new Servicio();
        servicio.setSalon(salon);
        aplicarDatos(servicio, request);

        Servicio guardado = servicioRepository.save(servicio);
        return servicioMapper.aRespuesta(guardado);
    }

    @Transactional(readOnly = true)
    public List<ServicioResponse> listar(Long salonId) {
        return servicioRepository.findBySalonId(salonId).stream()
                .map(servicioMapper::aRespuesta)
                .toList();
    }

    @Transactional
    public ServicioResponse actualizar(Long salonId, Long servicioId, ServicioRequest request) {
        Servicio servicio = servicioRepository.findByIdAndSalonId(servicioId, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado"));

        aplicarDatos(servicio, request);
        Servicio actualizado = servicioRepository.save(servicio);
        return servicioMapper.aRespuesta(actualizado);
    }

    private void aplicarDatos(Servicio servicio, ServicioRequest request) {
        servicio.setNombre(request.nombre().trim());
        servicio.setDescripcion(request.descripcion() != null ? request.descripcion().trim() : null);
        servicio.setDuracionMinutos(request.duracionMinutos());
        servicio.setPrecio(request.precio());
        servicio.setActivo(request.activo() == null || request.activo());
    }
}
