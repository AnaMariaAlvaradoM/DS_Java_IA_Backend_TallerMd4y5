package com.devsenior.sillon.servicio;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@Service
public class ServicioService {

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final ServicioMapper servicioMapper;

    public ServicioService(SalonRepository salonRepository,
                           ServicioRepository servicioRepository,
                           ServicioMapper servicioMapper) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.servicioMapper = servicioMapper;
    }

    @Transactional
    public ServicioResponse crear(Long salonId, ServicioRequest request) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));

        Servicio servicio = new Servicio(salon, request.nombre().trim(), normalizarDescripcion(request.descripcion()),
                request.duracionMinutos(), request.precio(), activo(request.activo()));
        servicioRepository.saveAndFlush(servicio);
        return servicioMapper.toResponse(servicio);
    }

    @Transactional(readOnly = true)
    public List<ServicioResponse> listar(Long salonId) {
        return servicioRepository.findBySalonIdOrderByNombreAsc(salonId).stream()
                .map(servicioMapper::toResponse)
                .toList();
    }

    @Transactional
    public ServicioResponse actualizar(Long salonId, Long id, ServicioRequest request) {
        Servicio servicio = servicioRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el servicio"));

        servicio.setNombre(request.nombre().trim());
        servicio.setDescripcion(normalizarDescripcion(request.descripcion()));
        servicio.setDuracionMinutos(request.duracionMinutos());
        servicio.setPrecio(request.precio());
        servicio.setActivo(activo(request.activo()));

        servicioRepository.saveAndFlush(servicio);
        return servicioMapper.toResponse(servicio);
    }

    private boolean activo(Boolean activo) {
        return activo == null || activo;
    }

    private String normalizarDescripcion(String descripcion) {
        if (descripcion == null) {
            return null;
        }
        String limpia = descripcion.trim();
        return limpia.isEmpty() ? null : limpia;
    }
}
