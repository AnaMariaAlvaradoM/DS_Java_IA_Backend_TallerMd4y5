package com.devsenior.salon.salon.repository;

import java.util.Optional;

import com.devsenior.salon.salon.model.Salon;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalonRepository
        extends JpaRepository<Salon, Long> {

    boolean existsBySlug(String slug);

    Optional<Salon> findBySlug(String slug);

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true)
    @Query("""
            UPDATE Salon salon
            SET salon.creditosIa = salon.creditosIa - 1
            WHERE salon.id = :salonId
              AND salon.creditosIa > 0
            """)
    int consumirCreditoIa(
            @Param("salonId") Long salonId);
}