package com.devsenior.sillon.cita;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Toda consulta filtra por salón. Los listados traen de una vez los datos que muestra la respuesta. */
public interface CitaRepository extends JpaRepository<Cita, Long> {

    @EntityGraph(attributePaths = {"cliente", "estilista", "servicio"})
    Optional<Cita> findByIdAndSalonId(Long id, Long salonId);

    /** Citas del salón que empiezan desde un momento y antes de otro. */
    @EntityGraph(attributePaths = {"cliente", "estilista", "servicio"})
    List<Cita> findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAscIdAsc(Long salonId,
            LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"cliente", "estilista", "servicio"})
    List<Cita> findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAscIdAsc(
            Long salonId, Long estilistaId, LocalDateTime desde, LocalDateTime hasta);

    /** Hay cruce si otra cita empieza antes del fin de la nueva y termina después de su inicio. */
    boolean existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(Long salonId,
            Long estilistaId, Collection<EstadoCita> estados, LocalDateTime fin, LocalDateTime inicio);

    /** Citas de un estilista que ocupan algún momento entre desde y hasta. */
    List<Cita> findBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(Long salonId,
            Long estilistaId, Collection<EstadoCita> estados, LocalDateTime hasta, LocalDateTime desde);
}
