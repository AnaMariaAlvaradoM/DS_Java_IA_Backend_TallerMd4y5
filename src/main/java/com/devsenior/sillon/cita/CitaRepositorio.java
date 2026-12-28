package com.devsenior.sillon.cita;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CitaRepositorio extends JpaRepository<Cita, Long> {

    Optional<Cita> findByIdAndSalonId(Long id, Long salonId);

    List<Cita> findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicio(Long salonId,
                                                                                    LocalDateTime desde, LocalDateTime hasta);

    List<Cita> findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicio(Long salonId,
                                                                                                  Long estilistaId, LocalDateTime desde, LocalDateTime hasta);

    /** Hay cruce si inicioExistente < finNuevo y finExistente > inicioNuevo. */
    boolean existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(Long estilistaId,
                                                                             Collection<EstadoCita> estados, LocalDateTime finNuevo, LocalDateTime inicioNuevo);

    /** Citas que ocupan agenda de un estilista en un día (para la disponibilidad de la Fase 5). */
    List<Cita> findByEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThan(Long estilistaId,
                                                                                      Collection<EstadoCita> estados, LocalDateTime desde, LocalDateTime hasta);
}