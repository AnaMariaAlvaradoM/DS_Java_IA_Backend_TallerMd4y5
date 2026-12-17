package com.devsenior.sillon.salon;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalonRepositorio extends JpaRepository<Salon, Long> {

    Optional<Salon> findBySlug(String slug);

    boolean existsBySlug(String slug);

    Optional<Salon> findByStripeSuscripcionId(String stripeSuscripcionId);

    /** Resta 1 solo si quedan créditos: dos peticiones a la vez nunca dejan el saldo en negativo. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Salon s set s.creditosIa = s.creditosIa - 1 where s.id = :id and s.creditosIa > 0")
    int consumirCredito(@Param("id") Long id);

    @Query("select s.creditosIa from Salon s where s.id = :id")
    Optional<Integer> creditosDe(@Param("id") Long id);
}