package com.devsenior.sillon.chat.repository;

import com.devsenior.sillon.chat.model.SolicitudContacto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de solicitudes de contacto aisladas por salón.
 */
public interface SolicitudContactoRepository extends JpaRepository<SolicitudContacto, Long> {

    List<SolicitudContacto> findBySalonIdOrderByFechaCreacionDesc(Long salonId);

    Optional<SolicitudContacto> findByIdAndSalonId(Long id, Long salonId);
}
