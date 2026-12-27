package com.devsenior.sillon.pago;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

/**
 * Aplica al salón lo que avisa Stripe. El cambio y el evento se guardan en la misma transacción: si algo falla,
 * no queda ninguno de los dos y Stripe vuelve a intentarlo.
 */
@Service
public class CompraServicio {

    private static final Logger log = LoggerFactory.getLogger(CompraServicio.class);

    private final SalonRepository salonRepository;
    private final EventoStripeRepository eventoStripeRepository;
    private final Clock reloj;
    private final int creditosPlanPro;
    private final int creditosPaquete;

    public CompraServicio(SalonRepository salonRepository, EventoStripeRepository eventoStripeRepository,
            Clock reloj, @Value("${sillon.creditos.plan-pro}") int creditosPlanPro,
            @Value("${sillon.creditos.paquete}") int creditosPaquete) {
        this.salonRepository = salonRepository;
        this.eventoStripeRepository = eventoStripeRepository;
        this.reloj = reloj;
        this.creditosPlanPro = creditosPlanPro;
        this.creditosPaquete = creditosPaquete;
    }

    @Transactional
    public boolean activarPlanPro(String eventoId, String tipoEvento, Long salonId, String suscripcionId) {
        return procesarUnaVez(eventoId, tipoEvento, salonId, salon -> {
            if (salon.getPlan() == Plan.PRO) {
                log.warn("El salón {} pagó otra suscripción PRO. Anterior: {}, nueva: {}", salonId,
                        salon.getStripeSuscripcionId(), suscripcionId);
            }
            salon.setPlan(Plan.PRO);
            salon.setStripeSuscripcionId(suscripcionId);
            salon.setCreditosIa(salon.getCreditosIa() + creditosPlanPro);
            return true;
        });
    }

    @Transactional
    public boolean sumarPaquete(String eventoId, String tipoEvento, Long salonId) {
        return procesarUnaVez(eventoId, tipoEvento, salonId, salon -> {
            salon.setCreditosIa(salon.getCreditosIa() + creditosPaquete);
            return true;
        });
    }

    /** El salón vuelve a GRATIS y conserva sus créditos, porque ya los pagó. */
    @Transactional
    public boolean cancelarPlanPro(String eventoId, String tipoEvento, Long salonId, String suscripcionId) {
        return procesarUnaVez(eventoId, tipoEvento, salonId, salon -> {
            if (!suscripcionId.equals(salon.getStripeSuscripcionId())) {
                return false;
            }
            salon.setPlan(Plan.GRATIS);
            salon.setStripeSuscripcionId(null);
            return true;
        });
    }

    /** El bloqueo va primero: si el mismo evento llega dos veces a la vez, el segundo espera y ya lo encuentra. */
    private boolean procesarUnaVez(String eventoId, String tipoEvento, Long salonId, Predicate<Salon> cambio) {
        Salon salon = salonRepository.buscarConBloqueo(salonId).orElse(null);
        if (salon == null) {
            log.warn("El evento {} menciona un salón que no existe", eventoId);
            return false;
        }
        if (eventoStripeRepository.existsById(eventoId) || !cambio.test(salon)) {
            return false;
        }
        eventoStripeRepository.save(new EventoStripe(eventoId, tipoEvento, LocalDateTime.now(reloj)));
        return true;
    }
}
