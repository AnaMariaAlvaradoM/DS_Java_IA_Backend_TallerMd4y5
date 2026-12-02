package com.devsenior.sillon.cita;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para las citas filtradas por salón y estilista.
 */
public interface CitaRepository extends JpaRepository<Cita, Long> {

    @EntityGraph(attributePaths = {"cliente", "estilista", "servicio"})
    List<Cita> findBySalonIdAndInicioBetweenOrderByInicioAsc(
            Long salonId,
            LocalDateTime desde,
            LocalDateTime hasta
    );

    @EntityGraph(attributePaths = {"cliente", "estilista", "servicio"})
    List<Cita> findBySalonIdAndEstilistaIdAndInicioBetweenOrderByInicioAsc(
            Long salonId,
            Long estilistaId,
            LocalDateTime desde,
            LocalDateTime hasta
    );

    @EntityGraph(attributePaths = {"cliente", "estilista", "servicio"})
    List<Cita> findBySalonIdAndEstilistaIdAndEstadoInAndInicioBetweenOrderByInicioAsc(
            Long salonId,
            Long estilistaId,
            Collection<EstadoCita> estados,
            LocalDateTime desde,
            LocalDateTime hasta
    );

    @EntityGraph(attributePaths = {"cliente", "estilista", "servicio"})
    @Query("""
            SELECT c FROM Cita c
            WHERE c.salon.id = :salonId
              AND c.estilista.id = :estilistaId
              AND c.estado IN :estados
              AND c.inicio < :fin
              AND c.fin > :inicio
            ORDER BY c.inicio ASC
            """)
    List<Cita> findCitasQueSeCruzan(
            @Param("salonId") Long salonId,
            @Param("estilistaId") Long estilistaId,
            @Param("estados") Collection<EstadoCita> estados,
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin
    );

    @EntityGraph(attributePaths = {"salon", "cliente", "estilista", "servicio"})
    Optional<Cita> findByIdAndSalonId(Long id, Long salonId);
}
