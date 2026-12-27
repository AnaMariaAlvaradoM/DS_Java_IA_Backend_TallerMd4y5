package com.devsenior.sillon.chat;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Toda consulta filtra por salón. */
public interface SolicitudContactoRepository extends JpaRepository<SolicitudContacto, Long> {

    Optional<SolicitudContacto> findByIdAndSalonId(Long id, Long salonId);

    List<SolicitudContacto> findBySalonIdOrderByFechaCreacionDescIdDesc(Long salonId);
}
