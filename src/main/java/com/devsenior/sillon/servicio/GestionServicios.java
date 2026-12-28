package com.devsenior.sillon.servicio;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.SalonRepositorio;

@Service
public class GestionServicios {

    private final ServicioRepositorio servicios;
    private final SalonRepositorio salones;
    private final ServicioMapper mapper;

    public GestionServicios(ServicioRepositorio servicios, SalonRepositorio salones, ServicioMapper mapper) {
        this.servicios = servicios;
        this.salones = salones;
        this.mapper = mapper;
    }

    @Transactional
    public ServicioRespuesta crear(Long salonId, ServicioSolicitud solicitud) {
        Servicio servicio = new Servicio();
        servicio.setSalon(salones.getReferenceById(salonId));
        mapper.copiar(solicitud, servicio);
        return mapper.aRespuesta(servicios.save(servicio));
    }

    @Transactional(readOnly = true)
    public List<ServicioRespuesta> listar(Long salonId) {
        return servicios.findBySalonIdOrderById(salonId).stream().map(mapper::aRespuesta).toList();
    }

    @Transactional
    public ServicioRespuesta actualizar(Long salonId, Long id, ServicioSolicitud solicitud) {
        Servicio servicio = servicios.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado"));
        mapper.copiar(solicitud, servicio);
        return mapper.aRespuesta(servicios.save(servicio));
    }
}