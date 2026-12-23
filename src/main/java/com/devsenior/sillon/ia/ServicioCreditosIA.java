package com.devsenior.sillon.ia;

import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.repository.SalonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio encargado de verificar y descontar atómicamente los créditos de IA de un salón.
 */
@Service
public class ServicioCreditosIA {

    private final SalonRepository salonRepository;

    public ServicioCreditosIA(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    /**
     * Verifica que el salón exista y cuente con al menos un crédito de IA disponible.
     */
    @Transactional(readOnly = true)
    public void verificar(Long salonId) {
        Integer creditos = salonRepository.obtenerCreditosIaPorId(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el salón."));

        if (creditos <= 0) {
            throw new PagoRequeridoException("El salón no tiene créditos de IA disponibles.");
        }
    }

    /**
     * Descuenta un crédito de IA de forma atómica y devuelve los créditos restantes.
     */
    @Transactional
    public int consumir(Long salonId) {
        int actualizados = salonRepository.descontarCreditoSiDisponible(salonId);

        if (actualizados == 0) {
            if (!salonRepository.existsById(salonId)) {
                throw new RecursoNoEncontradoException("No se encontró el salón.");
            }
            throw new PagoRequeridoException("El salón no tiene créditos de IA disponibles.");
        }

        return salonRepository.obtenerCreditosIaPorId(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el salón."));
    }
}
