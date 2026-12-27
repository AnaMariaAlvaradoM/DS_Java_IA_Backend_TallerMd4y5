package com.devsenior.sillon.servicio;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.salon.SalonRepository;

/** Reglas del catálogo de servicios de un salón. */
@Service
public class CatalogoServicio {

    private final ServicioRepository servicioRepository;
    private final SalonRepository salonRepository;

    public CatalogoServicio(ServicioRepository servicioRepository, SalonRepository salonRepository) {
        this.servicioRepository = servicioRepository;
        this.salonRepository = salonRepository;
    }

    @Transactional
    public ServicioRespuesta crear(Long salonId, ServicioPeticion peticion) {
        Servicio servicio = ServicioMapper.aEntidad(peticion, salonRepository.getReferenceById(salonId));
        return ServicioMapper.aRespuesta(servicioRepository.save(servicio));
    }

    @Transactional(readOnly = true)
    public List<ServicioRespuesta> listar(Long salonId) {
        return servicioRepository.findBySalonIdOrderById(salonId).stream()
                .map(ServicioMapper::aRespuesta)
                .toList();
    }

    @Transactional
    public ServicioRespuesta editar(Long salonId, Long servicioId, ServicioPeticion peticion) {
        Servicio servicio = servicioRepository.findByIdAndSalonId(servicioId, salonId)
                .orElseThrow(() -> new NoEncontradoException("El servicio no existe"));
        ServicioMapper.actualizar(servicio, peticion);
        return ServicioMapper.aRespuesta(servicio);
    }
}
