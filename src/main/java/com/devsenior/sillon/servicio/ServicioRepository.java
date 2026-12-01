package com.devsenior.sillon.servicio;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para los servicios filtrados por salón.
 */
public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    List<Servicio> findBySalonId(Long salonId);

    List<Servicio> findBySalonIdAndActivoTrue(Long salonId);

    Optional<Servicio> findByIdAndSalonId(Long id, Long salonId);

    List<Servicio> findByIdInAndSalonId(Collection<Long> ids, Long salonId);
}
