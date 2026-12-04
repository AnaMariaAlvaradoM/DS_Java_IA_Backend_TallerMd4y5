package com.devsenior.sillon.ia;

import com.devsenior.sillon.compartido.excepciones.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.SalonRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreditoService {

    private final SalonRepository salonRepository;

    public CreditoService(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    // Verificar disponibilidad de créditos
    @Transactional(readOnly = true)
    public void verificar(Long salonId) {

        int creditos = consultarSaldo(salonId);

        if (creditos <= 0) {

            throw new PagoRequeridoException(
                    "El salón no tiene créditos de IA disponibles"
            );
        }
    }

    // Consumir un crédito de manera atómica
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int consumir(Long salonId) {

        int registrosActualizados =
                salonRepository.consumirCredito(salonId);

        if (registrosActualizados == 0) {

            consultarSaldo(salonId);

            throw new PagoRequeridoException(
                    "El salón no tiene créditos de IA disponibles"
            );
        }

        return consultarSaldo(salonId);
    }

    // Consultar saldo actual
    private int consultarSaldo(Long salonId) {

        return salonRepository.consultarCreditos(salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón no encontrado"
                        )
                );
    }
}