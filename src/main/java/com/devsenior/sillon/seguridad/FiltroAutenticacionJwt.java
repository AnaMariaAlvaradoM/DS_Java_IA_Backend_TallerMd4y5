package com.devsenior.sillon.seguridad;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro por petición que valida el token Bearer JWT y autentica al usuario en el contexto de seguridad.
 */
@Component
public class FiltroAutenticacionJwt extends OncePerRequestFilter {

    private static final String PREFIJO_BEARER = "Bearer ";

    private final ServicioJwt servicioJwt;
    private final UserDetailsService userDetailsService;

    public FiltroAutenticacionJwt(ServicioJwt servicioJwt, UserDetailsService userDetailsService) {
        this.servicioJwt = servicioJwt;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (cabecera == null || !cabecera.startsWith(PREFIJO_BEARER)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = cabecera.substring(PREFIJO_BEARER.length()).trim();

        if (!token.isEmpty() && SecurityContextHolder.getContext().getAuthentication() == null) {
            autenticarSiTokenValido(token, request);
        }

        filterChain.doFilter(request, response);
    }

    private void autenticarSiTokenValido(String token, HttpServletRequest request) {
        try {
            if (!servicioJwt.esTokenValido(token)) {
                return;
            }
            String correo = servicioJwt.extraerCorreo(token);
            UserDetails usuario = userDetailsService.loadUserByUsername(correo);

            if (!usuario.isEnabled()) {
                return;
            }

            UsernamePasswordAuthenticationToken autenticacion = new UsernamePasswordAuthenticationToken(
                    usuario,
                    null,
                    usuario.getAuthorities()
            );
            autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(autenticacion);
        } catch (JwtException | UsernameNotFoundException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
        }
    }
}
