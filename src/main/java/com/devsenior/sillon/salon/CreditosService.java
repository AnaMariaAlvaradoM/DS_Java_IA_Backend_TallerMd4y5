package com.devsenior.sillon.salon;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;

/**
 * Créditos de IA: un crédito por respuesta. Se verifica antes de llamar a la IA y se consume cuando la IA ya
 * respondió (los tokens ya se gastaron).
 */
@Service
public class CreditosService {

    private static final String SIN_CREDITOS = "El salón no tiene créditos de IA. Compre un paquete o active el plan PRO";

    private final SalonRepository salonRepository;

    public CreditosService(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    @Transactional(readOnly = true)
    public void verificar(Long salonId) {
        int creditos = salonRepository.creditosDe(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El salón no existe"));
        if (creditos <= 0) {
            throw new PagoRequeridoException(SIN_CREDITOS);
        }
    }

    /**
     * Resta un crédito y devuelve los que quedan.
     */
    @Transactional
    public int consumir(Long salonId) {
        if (salonRepository.consumirCredito(salonId) == 0) {
            throw new PagoRequeridoException(SIN_CREDITOS);
        }
        return salonRepository.creditosDe(salonId).orElse(0);
    }
}
