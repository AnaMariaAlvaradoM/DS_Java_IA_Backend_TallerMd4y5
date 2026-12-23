package com.devsenior.sillon.usuario.repository;

import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    boolean existsByEmail(String email);

    Optional<Usuario> findByEmail(String email);

    long countBySalonIdAndRol(Long salonId, Rol rol);

    @EntityGraph(attributePaths = "servicios")
    List<Usuario> findBySalonIdAndRolOrderByNombreAsc(Long salonId, Rol rol);

    @EntityGraph(attributePaths = "servicios")
    List<Usuario> findBySalonIdAndRolAndActivoTrueOrderByNombreAsc(Long salonId, Rol rol);

    @EntityGraph(attributePaths = "servicios")
    Optional<Usuario> findByIdAndSalonIdAndRol(Long id, Long salonId, Rol rol);
}
