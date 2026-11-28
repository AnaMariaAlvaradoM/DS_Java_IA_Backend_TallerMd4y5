package com.devsenior.sillon.salon;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.dto.ConfiguracionRequest;
import com.devsenior.sillon.salon.dto.SalonDTO;

@Service
public class SalonService {

    private final SalonRepository salonRepository;
    private final SalonMapper salonMapper;

    public SalonService(SalonRepository salonRepository, SalonMapper salonMapper) {
        this.salonRepository = salonRepository;
        this.salonMapper = salonMapper;
    }

    @Transactional(readOnly = true)
    public SalonDTO obtener(Long salonId) {
        return salonMapper.aDTO(buscar(salonId));
    }

    /**
     * El salón siempre sale del usuario autenticado, nunca de un id que llegue en la URL o en el cuerpo.
     */
    @Transactional
    public SalonDTO configurar(Long salonId, ConfiguracionRequest request) {
        if (!request.horaApertura().isBefore(request.horaCierre())) {
            throw new ReglaNegocioException("La hora de apertura debe ser anterior a la hora de cierre");
        }
        Salon salon = buscar(salonId);
        salon.setConfiguracion(new ConfiguracionSalon(request.horaApertura(), request.horaCierre(),
                request.abreDomingos(), request.intervaloMinutos()));
        return salonMapper.aDTO(salonRepository.save(salon));
    }

    @Transactional(readOnly = true)
    public List<SalonDTO> listarTodos() {
        return salonRepository.findAll(Sort.by("id")).stream().map(salonMapper::aDTO).toList();
    }

    public Salon buscar(Long salonId) {
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El salón no existe"));
    }
}
