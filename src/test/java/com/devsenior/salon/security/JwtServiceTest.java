package com.devsenior.salon.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;

class JwtServiceTest {
    private final JwtService jwtService = new JwtService("long-random-test-secret-with-at-least-32-bytes");

    @Test
    void tokenValidoRecuperaUsuarioYSalon() {
        Salon salon = new Salon();
        salon.setId(42L);
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        usuario.setEmail("staff@example.com");
        usuario.setRol(RolUsuario.ESTILISTA);
        usuario.setSalon(salon);

        UsuarioAutenticado principal = jwtService.verify(jwtService.issue(usuario));

        assertEquals(10L, principal.id());
        assertEquals("staff@example.com", principal.email());
        assertEquals(RolUsuario.ESTILISTA, principal.rol());
        assertEquals(42L, principal.salonId());
    }

    @Test
    void rechazaTokenAlterado() {
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        usuario.setEmail("admin@example.com");
        usuario.setRol(RolUsuario.ADMIN);
        String[] parts = jwtService.issue(usuario).split("\\.");
        parts[1] = (parts[1].startsWith("A") ? "B" : "A") + parts[1].substring(1);

        assertThrows(IllegalArgumentException.class, () -> jwtService.verify(String.join(".", parts)));
    }
}
