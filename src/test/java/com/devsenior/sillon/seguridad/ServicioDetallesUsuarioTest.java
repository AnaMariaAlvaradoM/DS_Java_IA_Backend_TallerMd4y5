package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioDetallesUsuarioTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ServicioDetallesUsuario servicioDetallesUsuario;

    @Test
    void debeCargarUsuarioPrincipalNormalizandoCorreo() {
        Salon salon = new Salon();
        salon.setId(33L);

        Usuario usuario = new Usuario();
        usuario.setId(5L);
        usuario.setEmail("dueno@sillon.co");
        usuario.setPasswordHash("hash_seguro");
        usuario.setRol(Rol.DUENO);
        usuario.setActivo(true);
        usuario.setSalon(salon);

        when(usuarioRepository.findByEmail("dueno@sillon.co")).thenReturn(Optional.of(usuario));

        UserDetails resultado = servicioDetallesUsuario.loadUserByUsername("  Dueno@Sillon.co ");

        UsuarioPrincipal principal = assertInstanceOf(UsuarioPrincipal.class, resultado);
        assertEquals(5L, principal.getId());
        assertEquals(33L, principal.getSalonId());
        assertEquals("dueno@sillon.co", principal.getUsername());
        verify(usuarioRepository).findByEmail("dueno@sillon.co");
    }

    @Test
    void debeLanzarExcepcionCuandoUsuarioNoExiste() {
        when(usuarioRepository.findByEmail("noexiste@sillon.co")).thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> servicioDetallesUsuario.loadUserByUsername("noexiste@sillon.co")
        );
    }
}
