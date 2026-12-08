package com.devsenior.sillon.salon;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;

@Service
public class SalonService {

    private final SalonRepository salonRepository;
    private final SalonMapper salonMapper;

    public SalonService(SalonRepository salonRepository, SalonMapper salonMapper) {
        this.salonRepository = salonRepository;
        this.salonMapper = salonMapper;
    }

    @Transactional(readOnly = true)
    public SalonResponse obtener(Long salonId) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));
        return salonMapper.toResponse(salon);
    }

    @Transactional(readOnly = true)
    public List<SalonResponse> listarTodos() {
        return salonRepository.findAllByOrderByIdAsc().stream()
                .map(salonMapper::toResponse)
                .toList();
    }

    @Transactional
    public SalonResponse actualizarConfiguracion(Long salonId, ConfiguracionSalonRequest request) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));

        if (!request.horaApertura().isBefore(request.horaCierre())) {
            throw new ReglaNegocioException("La hora de apertura debe ser anterior a la hora de cierre");
        }

        ConfiguracionSalon configuracion = salon.getConfiguracion();
        configuracion.setHoraApertura(request.horaApertura());
        configuracion.setHoraCierre(request.horaCierre());
        configuracion.setAbreDomingos(request.abreDomingos());
        configuracion.setIntervaloMinutos(request.intervaloMinutos());

        salonRepository.saveAndFlush(salon);
        return salonMapper.toResponse(salon);
    }
}
