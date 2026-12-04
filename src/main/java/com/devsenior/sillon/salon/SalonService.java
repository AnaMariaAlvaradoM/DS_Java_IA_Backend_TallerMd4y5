package com.devsenior.sillon.salon;

import com.devsenior.sillon.salon.dto.SalonResponse;
import com.devsenior.sillon.salon.dto.ConfiguracionSalonRequest;
import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepciones.ReglaNegocioException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SalonService {

    private final SalonRepository salonRepository;
    private final SalonMapper salonMapper;

    public SalonService(
            SalonRepository salonRepository,
            SalonMapper salonMapper) {

        this.salonRepository = salonRepository;
        this.salonMapper = salonMapper;
    }

    @Transactional(readOnly = true)
    public SalonResponse obtenerSalon(Long salonId) {

        Salon salon = buscarSalon(salonId);

        return salonMapper.toResponse(salon);
    }

    @Transactional
    public SalonResponse actualizarConfiguracion(
            Long salonId,
            ConfiguracionSalonRequest request) {

        Salon salon = buscarSalon(salonId);

        if (!request.horaApertura().isBefore(request.horaCierre())) {
            throw new ReglaNegocioException(
                    "La hora de apertura debe ser anterior a la hora de cierre"
            );
        }

        ConfiguracionSalon configuracion = new ConfiguracionSalon(
                request.horaApertura(),
                request.horaCierre(),
                request.abreDomingos(),
                request.intervaloMinutos()
        );

        salon.setConfiguracion(configuracion);

        return salonMapper.toResponse(salon);
    }

    private Salon buscarSalon(Long salonId) {

        return salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Salón no encontrado"
                ));
    }
}