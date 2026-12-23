package com.devsenior.sillon.salon.repository;

import com.devsenior.sillon.salon.model.Salon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SalonRepository
        extends JpaRepository<Salon, Long> {

    boolean existsBySlug(String slug);

    Optional<Salon> findBySlug(String slug);

    Optional<Salon> findByStripeSuscripcionId(String stripeSuscripcionId);

    @Query("SELECT s.creditosIa FROM Salon s WHERE s.id = :salonId")
    Optional<Integer> obtenerCreditosIaPorId(@Param("salonId") Long salonId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Salon s SET s.creditosIa = s.creditosIa - 1 WHERE s.id = :salonId AND s.creditosIa > 0")
    int descontarCreditoSiDisponible(@Param("salonId") Long salonId);
}
