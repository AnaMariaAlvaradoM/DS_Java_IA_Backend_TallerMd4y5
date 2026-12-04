package com.devsenior.sillon.salon;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface SalonRepository
        extends JpaRepository<Salon, Long> {

    // Búsqueda de salón por slug
    Optional<Salon> findBySlug(String slug);

    // Existencia de slug
    boolean existsBySlug(String slug);

    // Búsqueda por ID de suscripción de Stripe
    Optional<Salon> findByStripeSuscripcionId(
            String stripeSuscripcionId);

    // Búsqueda de salón con bloqueo pesimista
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Salon> findSalonById(Long id);

    // Búsqueda por suscripción con bloqueo pesimista
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Salon> findSalonByStripeSuscripcionId(
            String stripeSuscripcionId);

}