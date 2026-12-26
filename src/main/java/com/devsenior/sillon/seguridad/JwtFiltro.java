package com.devsenior.sillon.seguridad;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lee el token de cada petición y deja al usuario autenticado. Si el token no sirve, la petición sigue
 * sin autenticar y las reglas de acceso responden 401. Lo crea SeguridadConfig; no es un componente
 * para que solo se ejecute dentro de la cadena de seguridad.
 */
public class JwtFiltro extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtServicio jwtServicio;
    private final UsuarioDetallesServicio usuarioDetallesServicio;

    public JwtFiltro(JwtServicio jwtServicio, UsuarioDetallesServicio usuarioDetallesServicio) {
        this.jwtServicio = jwtServicio;
        this.usuarioDetallesServicio = usuarioDetallesServicio;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String cabecera = peticion.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera != null && cabecera.startsWith(PREFIJO)) {
            jwtServicio.leerEmail(cabecera.substring(PREFIJO.length()).strip()).ifPresent(this::autenticar);
        }
        cadena.doFilter(peticion, respuesta);
    }

    private void autenticar(String email) {
        try {
            UsuarioPrincipal usuario = usuarioDetallesServicio.loadUserByUsername(email);
            if (usuario.isEnabled()) {
                SecurityContext contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(usuario, null,
                        usuario.getAuthorities()));
                SecurityContextHolder.setContext(contexto);
            }
        } catch (UsernameNotFoundException ex) {
            // El usuario del token ya no existe: la petición sigue sin autenticar
        }
    }
}
