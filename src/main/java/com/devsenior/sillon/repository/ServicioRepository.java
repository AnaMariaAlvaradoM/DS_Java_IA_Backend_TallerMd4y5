package com.devsenior.sillon.repository;

import com.devsenior.sillon.entity.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {
    List<Servicio> findByTenantIdAndActivoTrue(Long tenantId);
}