package com.devsenior.sillon.salon;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface SalonRepository extends JpaRepository<Salon, Long> {

    Optional<Salon> findBySlug(String slug);

    boolean existsBySlug(String slug);

    Optional<Salon> findByStripeSuscripcionId(String stripeSuscripcionId);

    /** Reserva el salón hasta que termine la transacción: otra petición que lo pida así espera su turno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Salon s where s.id = :id")
    Optional<Salon> buscarConBloqueo(@Param("id") Long id);

    /** Igual que buscarConBloqueo, para las rutas públicas que ubican el salón por su slug. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Salon s where s.slug = :slug")
    Optional<Salon> buscarPorSlugConBloqueo(@Param("slug") String slug);

    /** Resta un crédito solo si queda alguno, en una sola instrucción. Devuelve 0 si no había. */
    @Modifying
    @Query("update Salon s set s.creditosIa = s.creditosIa - 1 where s.id = :id and s.creditosIa > 0")
    int consumirCredito(@Param("id") Long id);

    @Query("select s.creditosIa from Salon s where s.id = :id")
    Optional<Integer> buscarCreditos(@Param("id") Long id);
}
