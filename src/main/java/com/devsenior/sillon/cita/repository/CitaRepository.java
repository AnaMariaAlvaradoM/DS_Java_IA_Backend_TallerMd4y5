package com.devsenior.sillon.cita.repository;

import com.devsenior.sillon.cita.model.Cita;
import com.devsenior.sillon.cita.model.EstadoCita;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    boolean existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
            Long salonId,
            Long estilistaId,
            Collection<EstadoCita> estados,
            LocalDateTime fin,
            LocalDateTime inicio
    );

    Optional<Cita> findByIdAndSalonId(Long id, Long salonId);

    List<Cita> findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            Long salonId,
            LocalDateTime inicioDia,
            LocalDateTime inicioDiaSiguiente
    );

    List<Cita> findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            Long salonId,
            Long estilistaId,
            LocalDateTime inicioDia,
            LocalDateTime inicioDiaSiguiente
    );

    List<Cita> findBySalonIdAndEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            Long salonId,
            Long estilistaId,
            Collection<EstadoCita> estados,
            LocalDateTime inicioDia,
            LocalDateTime inicioDiaSiguiente
    );
}
