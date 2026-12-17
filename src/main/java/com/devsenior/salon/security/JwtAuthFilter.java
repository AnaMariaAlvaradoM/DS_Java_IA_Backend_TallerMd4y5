package com.devsenior.salon.security;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        System.out.println("URL: " + request.getRequestURI());

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);


        if (header != null && header.startsWith("Bearer ")) {
            try {
                UsuarioAutenticado tokenPrincipal = jwtService.verify(header.substring(7));
                var usuario = usuarioRepository.findById(tokenPrincipal.id())
                        .orElseThrow(() -> new IllegalArgumentException("Usuario eliminado"));
                UsuarioAutenticado principal = new UsuarioAutenticado(
                        usuario.getId(), usuario.getEmail(), usuario.getRol(),
                        usuario.getSalon() == null ? null : usuario.getSalon().getId());
                var authentication = new UsernamePasswordAuthenticationToken(
                        principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + principal.rol().name())));

                System.out.println("JWT OK");

                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (IllegalArgumentException exception) {
                SecurityContextHolder.clearContext();
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token inválido o expirado");
                return;
            } catch (ResponseStatusException exception) {
                SecurityContextHolder.clearContext();
                response.sendError(exception.getStatusCode().value(), "La autenticación no está configurada");
                return;
            } catch (IllegalStateException exception) {
                SecurityContextHolder.clearContext();
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                        "La autenticación no está configurada");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
