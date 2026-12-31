package com.devsenior.sillon.repository;

import com.devsenior.sillon.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long> {
    List<Cita> findByTenantId(Long tenantId);
    List<Cita> findByTenantIdAndClienteId(Long tenantId, Long clienteId);
    List<Cita> findByTenantIdAndBarberoId(Long tenantId, Long barberoId);
}