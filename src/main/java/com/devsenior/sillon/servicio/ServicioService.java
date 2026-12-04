package com.devsenior.sillon.servicio;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.dto.ServicioDTO;
import com.devsenior.sillon.servicio.dto.ServicioRequest;

@Service
public class ServicioService {

    private final ServicioRepository servicioRepository;
    private final SalonRepository salonRepository;
    private final ServicioMapper servicioMapper;

    public ServicioService(ServicioRepository servicioRepository, SalonRepository salonRepository,
                           ServicioMapper servicioMapper) {
        this.servicioRepository = servicioRepository;
        this.salonRepository = salonRepository;
        this.servicioMapper = servicioMapper;
    }

    @Transactional
    public ServicioDTO crear(Long salonId, ServicioRequest request) {
        Salon salon = salonRepository.getReferenceById(salonId);
        Servicio servicio = new Servicio();
        servicio.setSalon(salon);
        servicioMapper.copiar(request, servicio);
        return servicioMapper.aDTO(servicioRepository.save(servicio));
    }

    @Transactional(readOnly = true)
    public List<ServicioDTO> listar(Long salonId) {
        return servicioRepository.findBySalonIdOrderByIdAsc(salonId).stream().map(servicioMapper::aDTO).toList();
    }

    /**
     * Se busca por id y salón a la vez: un servicio de otro salón no aparece (404).
     */
    @Transactional
    public ServicioDTO actualizar(Long salonId, Long id, ServicioRequest request) {
        Servicio servicio = servicioRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El servicio no existe"));
        servicioMapper.copiar(request, servicio);
        return servicioMapper.aDTO(servicioRepository.save(servicio));
    }
}
