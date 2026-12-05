package com.devsenior.sillon.salon.service;

import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.dto.RespuestaSalon;
import com.devsenior.sillon.salon.dto.SolicitudConfiguracionSalon;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Casos de uso para consultar y configurar el salón del usuario autenticado.
 */
@Service
public class ServicioSalon {

    private final SalonRepository salonRepository;

    public ServicioSalon(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    /**
     * Obtiene la información del salón perteneciente al usuario autenticado.
     */
    @Transactional(readOnly = true)
    public RespuestaSalon obtenerMiSalon(Long salonId) {
        Salon salon = buscarSalonPorId(salonId);
        return RespuestaSalon.desde(salon);
    }

    /**
     * Actualiza la configuración de horario del salón validando que apertura sea anterior a cierre.
     */
    @Transactional
    public RespuestaSalon actualizarConfiguracion(Long salonId, SolicitudConfiguracionSalon solicitud) {
        if (!solicitud.horaApertura().isBefore(solicitud.horaCierre())) {
            throw new ReglaDeNegocioException("La hora de apertura debe ser anterior a la hora de cierre.");
        }

        Salon salon = buscarSalonPorId(salonId);
        ConfiguracionSalon configuracion = salon.getConfiguracion() != null
                ? salon.getConfiguracion()
                : new ConfiguracionSalon();
        configuracion.setHoraApertura(solicitud.horaApertura());
        configuracion.setHoraCierre(solicitud.horaCierre());
        configuracion.setAbreDomingo(solicitud.abreDomingos());
        configuracion.setIntervaloMinutos(solicitud.intervaloMinutos());
        salon.setConfiguracion(configuracion);

        Salon salonActualizado = salonRepository.save(salon);
        return RespuestaSalon.desde(salonActualizado);
    }

    /**
     * Lista todos los salones registrados para la vista administrativa.
     */
    @Transactional(readOnly = true)
    public List<RespuestaSalon> listarTodos() {
        return salonRepository.findAll().stream()
                .map(RespuestaSalon::desde)
                .toList();
    }

    private Salon buscarSalonPorId(Long salonId) {
        if (salonId == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado."));
    }
}
