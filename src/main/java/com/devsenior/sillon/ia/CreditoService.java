package com.devsenior.sillon.ia;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@Service
public class CreditoService {

    private final SalonRepository salonRepository;

    public CreditoService(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    @Transactional(readOnly = true)
    public void verificar(Long salonId) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));
        if (salon.getCreditosIa() <= 0) {
            throw new PagoRequeridoException("No hay créditos de IA disponibles");
        }
    }

    @Transactional
    public int consumir(Long salonId) {
        int actualizados = salonRepository.consumirCredito(salonId);
        if (actualizados == 0) {
            throw new PagoRequeridoException("No hay créditos de IA disponibles");
        }
        return salonRepository.obtenerCreditosIa(salonId).orElse(0);
    }
}
