package com.devsenior.sillon.usuario;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    long countBySalonIdAndRol(Long salonId, Rol rol);

    List<Usuario> findBySalonIdAndRol(Long salonId, Rol rol);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findByIdAndSalonIdAndRol(
            Long id,
            Long salonId,
            Rol rol
    );

    List<Usuario> findBySalonIdAndRolAndActivoTrue(
            Long salonId,
            Rol rol
    );

    // Consulta sin bloqueo para disponibilidad pública
    Optional<Usuario> findUsuarioByIdAndSalonIdAndRol(
            Long id,
            Long salonId,
            Rol rol
    );
}