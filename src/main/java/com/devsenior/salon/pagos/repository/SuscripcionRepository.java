package com.devsenior.salon.pagos.repository;

import java.util.Optional;

import com.devsenior.salon.pagos.model.Suscripcion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SuscripcionRepository
        extends JpaRepository<Suscripcion, Long> {

    Optional<Suscripcion> findBySalonId(
            Long salonId);

    Optional<Suscripcion> findByStripeSubscriptionId(
            String stripeSubscriptionId);
}