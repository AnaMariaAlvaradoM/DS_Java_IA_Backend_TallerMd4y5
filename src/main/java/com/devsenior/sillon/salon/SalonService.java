package com.devsenior.sillon.salon;

import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.dto.ConfiguracionSalonRequest;
import com.devsenior.sillon.salon.dto.SalonResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso para consultar y configurar el salón del usuario autenticado.
 */
@Service
public class SalonService {

    private final SalonRepository salonRepository;
    private final SalonMapper salonMapper;

    public SalonService(SalonRepository salonRepository, SalonMapper salonMapper) {
        this.salonRepository = salonRepository;
        this.salonMapper = salonMapper;
    }

    @Transactional(readOnly = true)
    public SalonResponse obtenerMiSalon(Long salonId) {
        Salon salon = buscarSalon(salonId);
        return salonMapper.aRespuesta(salon);
    }

    @Transactional
    public SalonResponse actualizarConfiguracion(Long salonId, ConfiguracionSalonRequest request) {
        if (!request.horaApertura().isBefore(request.horaCierre())) {
            throw new ConflictoException("La hora de apertura debe ser anterior a la hora de cierre");
        }

        Salon salon = buscarSalon(salonId);
        ConfiguracionSalon configuracion = salon.getConfiguracion();
        if (configuracion == null) {
            configuracion = new ConfiguracionSalon();
            salon.setConfiguracion(configuracion);
        }
        configuracion.setHoraApertura(request.horaApertura());
        configuracion.setHoraCierre(request.horaCierre());
        configuracion.setAbreDomingos(request.abreDomingos());
        configuracion.setIntervaloMinutos(request.intervaloMinutos());

        Salon actualizado = salonRepository.save(salon);
        return salonMapper.aRespuesta(actualizado);
    }

    private Salon buscarSalon(Long salonId) {
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
    }
}
