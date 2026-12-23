package com.devsenior.sillon.pago.repository;

import com.devsenior.sillon.pago.model.EventoStripe;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio para consultar y registrar eventos procesados de Stripe.
 */
public interface EventoStripeRepository extends JpaRepository<EventoStripe, Long> {

    boolean existsByStripeEventId(String stripeEventId);
}
