package com.devsenior.sillon.salon;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;

@Service
public class SalonServicio {

    private final SalonRepository salonRepository;

    public SalonServicio(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    @Transactional(readOnly = true)
    public SalonRespuesta ver(Long salonId) {
        return SalonRespuesta.de(buscar(salonId));
    }

    /** Solo para el administrador de la plataforma. */
    @Transactional(readOnly = true)
    public List<SalonRespuesta> listarTodos() {
        return salonRepository.findAll(Sort.by("id")).stream().map(SalonRespuesta::de).toList();
    }

    @Transactional
    public SalonRespuesta configurar(Long salonId, ConfiguracionPeticion peticion) {
        if (!peticion.horaApertura().isBefore(peticion.horaCierre())) {
            throw new ReglaNegocioException("La hora de apertura debe ser anterior a la hora de cierre");
        }
        Salon salon = buscar(salonId);
        salon.setConfiguracion(new ConfiguracionSalon(peticion.horaApertura(), peticion.horaCierre(),
                peticion.abreDomingos(), peticion.intervaloMinutos()));
        return SalonRespuesta.de(salon);
    }

    private Salon buscar(Long salonId) {
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("El salón no existe"));
    }
}
