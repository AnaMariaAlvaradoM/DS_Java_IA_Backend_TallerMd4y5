package com.devsenior.sillon.ia;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.SalonRepositorio;

@Service
public class ServicioCreditos {

    private static final String SIN_CREDITOS = "El salón no tiene créditos de IA. Compra un paquete o pasa al plan PRO";

    private final SalonRepositorio salones;

    public ServicioCreditos(SalonRepositorio salones) {
        this.salones = salones;
    }

    /** Antes de llamar a la IA: sin créditos responde 402 y la IA no se llama. */
    @Transactional(readOnly = true)
    public void verificar(Long salonId) {
        int creditos = salones.creditosDe(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
        if (creditos <= 0) {
            throw new PagoRequeridoException(SIN_CREDITOS);
        }
    }

    /** Después de que la IA respondió. Devuelve los créditos que quedan. */
    @Transactional
    public int consumir(Long salonId) {
        if (salones.consumirCredito(salonId) == 0) {
            throw new PagoRequeridoException(SIN_CREDITOS);
        }
        return salones.creditosDe(salonId).orElse(0);
    }
}
