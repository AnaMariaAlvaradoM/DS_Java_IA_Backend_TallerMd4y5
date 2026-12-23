package com.devsenior.sillon.salon;

import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio para verificar y descontar de forma atómica los créditos de IA de cada salón.
 */
@Service
public class CreditosIaService {

    private final SalonRepository salonRepository;

    public CreditosIaService(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    @Transactional(readOnly = true)
    public void verificarCreditos(Long salonId) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
        if (salon.getCreditosIa() <= 0) {
            throw new PagoRequeridoException("El salón no tiene créditos de IA disponibles");
        }
    }

    @Transactional
    public int consumirCredito(Long salonId) {
        int filasActualizadas = salonRepository.descontarCreditoSiDisponible(salonId);
        if (filasActualizadas == 0) {
            throw new PagoRequeridoException("El salón no tiene créditos de IA disponibles");
        }
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
        return salon.getCreditosIa();
    }
}
