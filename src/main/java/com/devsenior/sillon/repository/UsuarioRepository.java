package com.devsenior.sillon.repository;

import com.devsenior.sillon.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByEmail(String email);
    List<Usuario> findByTenantId(Long tenantId);
    List<Usuario> findByTenantIdAndRol(Long tenantId, String rol);
}