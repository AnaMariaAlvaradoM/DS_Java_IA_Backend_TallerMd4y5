package com.devsenior.sillon.salon;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;

/** Créditos de IA del salón: se verifican antes de llamar a la IA y se consumen cuando ella responde. */
@Service
public class CreditoServicio {

    private final SalonRepository salonRepository;

    public CreditoServicio(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    @Transactional(readOnly = true)
    public void verificar(Long salonId) {
        if (creditos(salonId) <= 0) {
            throw sinCreditos();
        }
    }

    /** Resta un crédito y devuelve los que quedan. Si otra petición gastó el último, responde 402. */
    @Transactional
    public int consumir(Long salonId) {
        if (salonRepository.consumirCredito(salonId) == 0) {
            throw sinCreditos();
        }
        return creditos(salonId);
    }

    private int creditos(Long salonId) {
        return salonRepository.buscarCreditos(salonId)
                .orElseThrow(() -> new NoEncontradoException("El salón no existe"));
    }

    private static PagoRequeridoException sinCreditos() {
        return new PagoRequeridoException("El salón no tiene créditos de IA");
    }
}
