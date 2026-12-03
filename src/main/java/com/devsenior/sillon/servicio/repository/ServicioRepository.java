package com.devsenior.sillon.servicio.repository;

import com.devsenior.sillon.servicio.model.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de servicios con consultas aisladas por salón.
 */
public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    List<Servicio> findBySalonIdOrderByNombreAsc(Long salonId);

    List<Servicio> findBySalonIdAndActivoTrueOrderByNombreAsc(Long salonId);

    Optional<Servicio> findByIdAndSalonId(Long id, Long salonId);

    List<Servicio> findByIdInAndSalonId(Collection<Long> ids, Long salonId);
}
