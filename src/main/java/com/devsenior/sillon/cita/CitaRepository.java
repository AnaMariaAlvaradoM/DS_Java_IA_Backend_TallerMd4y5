package com.devsenior.sillon.cita;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    @EntityGraph(attributePaths = {"servicio", "estilista", "cliente"})
    Optional<Cita> findByIdAndSalonId(Long id, Long salonId);

    /**
     * Hay cruce si una cita del estilista que ocupa agenda empieza antes del fin de la nueva
     * y termina después de su inicio.
     */
    boolean existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
            Long estilistaId, Collection<EstadoCita> estados, LocalDateTime fin, LocalDateTime inicio);

    List<Cita> findByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThanOrderByInicioAsc(
            Long estilistaId, Collection<EstadoCita> estados, LocalDateTime hasta, LocalDateTime desde);

    @EntityGraph(attributePaths = {"servicio", "estilista", "cliente"})
    List<Cita> findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            Long salonId, LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"servicio", "estilista", "cliente"})
    List<Cita> findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            Long salonId, Long estilistaId, LocalDateTime desde, LocalDateTime hasta);
}
