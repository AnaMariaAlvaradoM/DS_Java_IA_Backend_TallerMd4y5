package com.devsenior.sillon.servicio;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Toda búsqueda filtra por salón: un servicio ajeno no aparece. */
public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    Optional<Servicio> findByIdAndSalonId(Long id, Long salonId);

    List<Servicio> findBySalonIdOrderById(Long salonId);

    List<Servicio> findBySalonIdAndActivoTrueOrderById(Long salonId);

    List<Servicio> findByIdInAndSalonIdOrderById(Collection<Long> ids, Long salonId);
}
