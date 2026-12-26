package com.devsenior.sillon.usuario;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** Trae también el salón, porque la sesión siempre lo necesita. */
    @EntityGraph(attributePaths = "salon")
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);
}
