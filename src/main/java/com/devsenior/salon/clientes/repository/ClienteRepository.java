package com.devsenior.salon.clientes.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devsenior.salon.clientes.model.Cliente;

public interface ClienteRepository
        extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findBySalonIdAndTelefono(
            Long salonId,
            String telefono);

    List<Cliente> findAllBySalonIdOrderByNombreAsc(
            Long salonId);
}