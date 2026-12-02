package com.devsenior.sillon.pago;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para verificar y persistir los identificadores de eventos de Stripe procesados.
 */
public interface EventoStripeRepository extends JpaRepository<EventoStripe, String> {
}
