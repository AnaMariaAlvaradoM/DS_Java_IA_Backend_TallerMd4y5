package com.devsenior.sillon.cita;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CitaRepository
        extends JpaRepository<Cita, Long> {

    Optional<Cita> findByIdAndSalonId(
            Long id,
            Long salonId
    );

    List<Cita> findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            Long salonId,
            LocalDateTime desde,
            LocalDateTime hasta
    );

    List<Cita> findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            Long salonId,
            Long estilistaId,
            LocalDateTime desde,
            LocalDateTime hasta
    );

    boolean existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
            Long salonId,
            Long estilistaId,
            Collection<EstadoCita> estados,
            LocalDateTime fin,
            LocalDateTime inicio
    );

    List<Cita> findBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
            Long salonId,
            Long estilistaId,
            Collection<EstadoCita> estados,
            LocalDateTime fin,
            LocalDateTime inicio
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Cita> findCitaByIdAndSalonId(
            Long id,
            Long salonId
    );
}