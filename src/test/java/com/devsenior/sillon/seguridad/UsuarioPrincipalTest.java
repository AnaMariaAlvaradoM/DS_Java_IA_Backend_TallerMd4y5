package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioPrincipalTest {

    @Test
    void desdeUsuarioConSalonDebeExponerDatosYAutoridadDeRol() {
        Salon salon = new Salon();
        salon.setId(42L);

        Usuario usuario = new Usuario();
        usuario.setId(7L);
        usuario.setEmail("dueno@sillon.co");
        usuario.setPasswordHash("hash_bcrypt");
        usuario.setRol(Rol.DUENO);
        usuario.setActivo(true);
        usuario.setSalon(salon);

        UsuarioPrincipal principal = UsuarioPrincipal.desde(usuario);

        assertEquals(7L, principal.getId());
        assertEquals(42L, principal.getSalonId());
        assertEquals("dueno@sillon.co", principal.getEmail());
        assertEquals("dueno@sillon.co", principal.getUsername());
        assertEquals("hash_bcrypt", principal.getPassword());
        assertEquals(Rol.DUENO, principal.getRol());
        assertTrue(principal.isActivo());
        assertTrue(principal.isEnabled());
        assertEquals(1, principal.getAuthorities().size());
        String autoridad = principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElseThrow();
        assertEquals("ROLE_DUENO", autoridad);
    }

    @Test
    void adminSinSalonDebePermitirSalonIdNulo() {
        Usuario admin = new Usuario();
        admin.setId(1L);
        admin.setEmail("admin@sillon.co");
        admin.setPasswordHash("hash_admin");
        admin.setRol(Rol.ADMIN);
        admin.setActivo(true);

        UsuarioPrincipal principal = UsuarioPrincipal.desde(admin);

        assertNull(principal.getSalonId());
        assertEquals(Rol.ADMIN, principal.getRol());
        String autoridad = principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElseThrow();
        assertEquals("ROLE_ADMIN", autoridad);
    }

    @Test
    void usuarioInactivoDebeReflejarseEnIsEnabled() {
        UsuarioPrincipal principal = new UsuarioPrincipal(
                9L,
                15L,
                "estilista@sillon.co",
                "hash_estilista",
                Rol.ESTILISTA,
                false
        );

        assertFalse(principal.isActivo());
        assertFalse(principal.isEnabled());
        assertTrue(principal.isAccountNonExpired());
        assertTrue(principal.isAccountNonLocked());
        assertTrue(principal.isCredentialsNonExpired());
        String autoridad = principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElseThrow();
        assertEquals("ROLE_ESTILISTA", autoridad);
    }
}
