package com.devsenior.salon.citas.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import com.devsenior.salon.citas.model.Cita;
import com.devsenior.salon.citas.model.EstadoCita;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CitaRepository
        extends JpaRepository<Cita, Long> {

    @Query("""
            SELECT c
            FROM Cita c
            WHERE c.estilista.id = :estilistaId
              AND c.fecha = :fecha
              AND c.estado IN :estados
              AND c.horaInicio < :horaFin
              AND c.horaFin > :horaInicio
            """)
    @Lock(LockModeType.PESSIMISTIC_READ)
    List<Cita> findConflicts(
            @Param("estilistaId") Long estilistaId,
            @Param("fecha") LocalDate fecha,
            @Param("horaInicio") LocalTime horaInicio,
            @Param("horaFin") LocalTime horaFin,
            @Param("estados") List<EstadoCita> estados);

    List<Cita> findBySalonId(
            Long salonId);

    List<Cita> findBySalonIdAndEstilistaId(
            Long salonId,
            Long estilistaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Cita> findByIdAndSalonIdAndEstilistaId(
            Long id,
            Long salonId,
            Long estilistaId);

    @Query("""
            SELECT DISTINCT c
            FROM Cita c
            JOIN FETCH c.salon salon
            JOIN FETCH c.cliente cliente
            JOIN FETCH c.estilista estilista
            LEFT JOIN FETCH c.detalles detalle
            LEFT JOIN FETCH detalle.servicio servicio
            WHERE c.id = :citaId
              AND salon.id = :salonId
            """)
    Optional<Cita> buscarParaRecordatorio(
            @Param("citaId") Long citaId,
            @Param("salonId") Long salonId);

    List<Cita> findAllByEstilistaIdAndFechaAndEstadoIn(
            Long estilistaId,
            LocalDate fecha,
            List<EstadoCita> estados);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Cita> findByIdAndSalonId(
            Long id,
            Long salonId);
}
