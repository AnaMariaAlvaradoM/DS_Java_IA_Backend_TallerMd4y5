package com.devsenior.sillon.usuario;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para la gestión de usuarios.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "salon")
    Optional<Usuario> findByEmail(String email);

    long countBySalonIdAndRol(Long salonId, Rol rol);

    @EntityGraph(attributePaths = "servicios")
    List<Usuario> findBySalonIdAndRol(Long salonId, Rol rol);

    @EntityGraph(attributePaths = "servicios")
    List<Usuario> findBySalonIdAndRolAndActivoTrue(Long salonId, Rol rol);

    @EntityGraph(attributePaths = "servicios")
    Optional<Usuario> findByIdAndSalonIdAndRol(Long id, Long salonId, Rol rol);
}
