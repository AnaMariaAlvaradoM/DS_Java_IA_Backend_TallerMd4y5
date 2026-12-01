package com.devsenior.sillon.salon;

import org.springframework.data.jpa.repository.JpaRepository;

// Se puede encontrar un salon o no encontrar ninguno.
import java.util.Optional;

public interface SalonRepository extends JpaRepository<Salon, Long> {

    // Busqueda de salon por slug
    Optional<Salon> findBySlug(String slug);

    // Existencia de slug
    boolean existsBySlug(String slug);

    // Búsqueda por ID de suscripción de Stripe
    Optional<Salon> findByStripeSuscripcionId(String stripeSuscripcionId);

}
