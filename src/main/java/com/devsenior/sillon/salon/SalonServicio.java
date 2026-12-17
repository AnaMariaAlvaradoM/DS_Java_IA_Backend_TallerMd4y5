package com.devsenior.sillon.salon;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;

@Service
public class SalonServicio {

    private final SalonRepositorio salones;

    public SalonServicio(SalonRepositorio salones) {
        this.salones = salones;
    }

    @Transactional(readOnly = true)
    public SalonRespuesta obtener(Long salonId) {
        return SalonRespuesta.de(buscar(salonId));
    }

    @Transactional
    public SalonRespuesta actualizarConfiguracion(Long salonId, ConfiguracionSolicitud solicitud) {
        if (!solicitud.horaApertura().isBefore(solicitud.horaCierre())) {
            throw new ReglaNegocioException("La hora de apertura debe ser anterior a la de cierre");
        }
        Salon salon = buscar(salonId);
        ConfiguracionSalon configuracion = salon.getConfiguracion();
        configuracion.setHoraApertura(solicitud.horaApertura());
        configuracion.setHoraCierre(solicitud.horaCierre());
        configuracion.setAbreDomingos(solicitud.abreDomingos());
        configuracion.setIntervaloMinutos(solicitud.intervaloMinutos());
        return SalonRespuesta.de(salones.save(salon));
    }

    private Salon buscar(Long salonId) {
        return salones.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
    }
}