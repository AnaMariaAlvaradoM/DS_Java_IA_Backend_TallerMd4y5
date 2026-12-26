package com.devsenior.sillon.usuario;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** Trae también el salón, porque la sesión siempre lo necesita. */
    @EntityGraph(attributePaths = "salon")
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<Usuario> findByIdAndSalonIdAndRol(Long id, Long salonId, Rol rol);

    long countBySalonIdAndRol(Long salonId, Rol rol);

    /** Trae los servicios en la misma consulta, para no hacer una por cada estilista. */
    @EntityGraph(attributePaths = "servicios")
    List<Usuario> findBySalonIdAndRolOrderById(Long salonId, Rol rol);
}
