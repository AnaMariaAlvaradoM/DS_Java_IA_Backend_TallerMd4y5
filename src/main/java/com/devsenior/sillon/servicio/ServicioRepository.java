package com.devsenior.sillon.servicio;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    Optional<Servicio> findByIdAndSalonId(Long id, Long salonId);

    List<Servicio> findBySalonIdOrderByIdAsc(Long salonId);

    List<Servicio> findBySalonIdAndActivoTrueOrderByIdAsc(Long salonId);

    List<Servicio> findByIdInAndSalonId(Collection<Long> ids, Long salonId);
}
