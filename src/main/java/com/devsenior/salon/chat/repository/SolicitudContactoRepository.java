package com.devsenior.salon.chat.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devsenior.salon.chat.model.SolicitudContacto;

public interface SolicitudContactoRepository
        extends JpaRepository<SolicitudContacto, Long> {

    List<SolicitudContacto> findAllBySalonIdOrderByFechaCreacionDesc(
            Long salonId
    );

    Optional<SolicitudContacto> findByIdAndSalonId(
            Long id,
            Long salonId
    );
}