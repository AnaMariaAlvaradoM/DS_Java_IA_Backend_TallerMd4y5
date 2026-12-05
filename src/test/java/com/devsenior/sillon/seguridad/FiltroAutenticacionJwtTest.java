package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.usuario.model.Rol;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FiltroAutenticacionJwtTest {

    @Mock
    private ServicioJwt servicioJwt;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private FiltroAutenticacionJwt filtro;

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void sinCabeceraAuthorizationDebeContinuarSinAutenticar() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filtro.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(servicioJwt, userDetailsService);
    }

    @Test
    void conTokenInvalidoDebeContinuarSinAutenticar() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-invalido");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(servicioJwt.esTokenValido("token-invalido")).thenReturn(false);

        filtro.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void conTokenValidoYUsuarioActivoDebeAutenticarEnContexto() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-valido");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        UsuarioPrincipal principal = new UsuarioPrincipal(
                4L,
                12L,
                "dueno@sillon.co",
                "hash",
                Rol.DUENO,
                true
        );

        when(servicioJwt.esTokenValido("token-valido")).thenReturn(true);
        when(servicioJwt.extraerCorreo("token-valido")).thenReturn("dueno@sillon.co");
        when(userDetailsService.loadUserByUsername("dueno@sillon.co")).thenReturn(principal);

        filtro.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertSame(principal, auth.getPrincipal());
        assertEquals(1, auth.getAuthorities().size());
    }

    @Test
    void conTokenValidoYUsuarioInactivoNoDebeAutenticar() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-valido");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        UsuarioPrincipal inactivo = new UsuarioPrincipal(
                4L,
                12L,
                "inactivo@sillon.co",
                "hash",
                Rol.ESTILISTA,
                false
        );

        when(servicioJwt.esTokenValido("token-valido")).thenReturn(true);
        when(servicioJwt.extraerCorreo("token-valido")).thenReturn("inactivo@sillon.co");
        when(userDetailsService.loadUserByUsername("inactivo@sillon.co")).thenReturn(inactivo);

        filtro.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void conTokenValidoPeroUsuarioNoEncontradoNoDebeAutenticar() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-valido");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(servicioJwt.esTokenValido("token-valido")).thenReturn(true);
        when(servicioJwt.extraerCorreo("token-valido")).thenReturn("borrado@sillon.co");
        when(userDetailsService.loadUserByUsername("borrado@sillon.co"))
                .thenThrow(new UsernameNotFoundException("Usuario no encontrado"));

        filtro.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
