package com.devsenior.sillon.publico;

import com.devsenior.sillon.cita.CitaService;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.OrigenCita;
import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso público para registrar reservas en línea resolviendo el salón por su slug.
 */
@Service
public class ReservaPublicaService {

    private final SalonRepository salonRepository;
    private final CitaService citaService;

    public ReservaPublicaService(SalonRepository salonRepository, CitaService citaService) {
        this.salonRepository = salonRepository;
        this.citaService = citaService;
    }

    @Transactional
    public CitaResponse reservarEnLinea(String slug, CitaRequest request) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
        return citaService.agendarInterno(salon.getId(), request, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA);
    }
}
