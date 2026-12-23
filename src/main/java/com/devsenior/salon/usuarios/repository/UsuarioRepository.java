package com.devsenior.salon.usuarios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;

import jakarta.persistence.LockModeType;

public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    boolean existsByEmailIgnoreCase(
            String email);

    boolean existsByRol(
            RolUsuario rol);

    Optional<Usuario> findByEmailIgnoreCase(
            String email);

    Optional<Usuario> findByIdAndSalonId(
            Long id,
            Long salonId);

    List<Usuario> findAllBySalonId(
            Long salonId);

    List<Usuario> findAllBySalonIdAndRol(
            Long salonId,
            RolUsuario rol);

    Optional<Usuario> findByIdAndSalonIdAndRol(
            Long id,
            Long salonId,
            RolUsuario rol);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT usuario
            FROM Usuario usuario
            WHERE usuario.id = :id
            """)
    Optional<Usuario> findByIdForUpdate(
            @Param("id") Long id);

    long countBySalonIdAndRolAndActivoTrue(
            Long salonId,
            RolUsuario rol);

    List<Usuario> findAllBySalonIdAndRolAndActivoTrue(
            Long salonId,
            RolUsuario rol);

    Optional<Usuario> findByIdAndSalonIdAndRolAndActivoTrue(
            Long id,
            Long salonId,
            RolUsuario rol);
}