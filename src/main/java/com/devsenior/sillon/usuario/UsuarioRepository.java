package com.devsenior.sillon.usuario;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByIdAndSalonIdAndRol(Long id, Long salonId, Rol rol);

    boolean existsByEmail(String email);

    long countBySalonIdAndRol(Long salonId, Rol rol);

    List<Usuario> findBySalonIdAndRolOrderByNombreAsc(Long salonId, Rol rol);

    List<Usuario> findBySalonIdAndRolAndActivoTrueOrderByNombreAsc(Long salonId, Rol rol);
}
