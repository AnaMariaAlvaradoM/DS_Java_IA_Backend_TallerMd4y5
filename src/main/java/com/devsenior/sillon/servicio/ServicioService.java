package com.devsenior.sillon.servicio;

import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.dto.ServicioRequest;
import com.devsenior.sillon.servicio.dto.ServicioResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ServicioService {

    private final ServicioRepository servicioRepository;
    private final SalonRepository salonRepository;
    private final ServicioMapper servicioMapper;

    public ServicioService(
            ServicioRepository servicioRepository,
            SalonRepository salonRepository,
            ServicioMapper servicioMapper) {

        this.servicioRepository = servicioRepository;
        this.salonRepository = salonRepository;
        this.servicioMapper = servicioMapper;
    }

    @Transactional
    public ServicioResponse crearServicio(
            Long salonId, ServicioRequest request) {

        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón no encontrado"));

        Servicio servicio = servicioMapper.toEntity(request, salon);

        Servicio guardado = servicioRepository.save(servicio);

        return servicioMapper.toResponse(guardado);
    }

    @Transactional(readOnly = true)
    public List<ServicioResponse> listarServicios(Long salonId) {

        return servicioRepository.findBySalonId(salonId)
                .stream()
                .map(servicioMapper::toResponse)
                .toList();
    }

    @Transactional
    public ServicioResponse actualizarServicio(
            Long salonId, Long servicioId,
            ServicioRequest request) {

        Servicio servicio = servicioRepository
                .findByIdAndSalonId(servicioId, salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Servicio no encontrado"));

        servicioMapper.actualizarEntidad(servicio, request);

        return servicioMapper.toResponse(servicio);
    }
}