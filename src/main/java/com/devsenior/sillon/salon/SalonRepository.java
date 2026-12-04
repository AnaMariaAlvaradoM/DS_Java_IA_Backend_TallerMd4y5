package com.devsenior.sillon.salon;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    // Consulta del saldo de créditos de IA
    @Query("""
            SELECT s.creditosIa
            FROM Salon s
            WHERE s.id = :salonId
            """)
    Optional<Integer> consultarCreditos(
            @Param("salonId") Long salonId);

    // Consumo atómico de un crédito de IA
    @Modifying
    @Query("""
            UPDATE Salon s
            SET s.creditosIa = s.creditosIa - 1
            WHERE s.id = :salonId
            AND s.creditosIa > 0
            """)
    int consumirCredito(
            @Param("salonId") Long salonId);
}