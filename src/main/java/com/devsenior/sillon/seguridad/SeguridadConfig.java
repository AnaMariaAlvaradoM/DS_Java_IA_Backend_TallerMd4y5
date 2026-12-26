package com.devsenior.sillon.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Reglas de acceso: siguen la tabla de roles y permisos de SPEC.md. */
@Configuration
public class SeguridadConfig {

    private static final String DUENO = "DUENO";
    private static final String ESTILISTA = "ESTILISTA";
    private static final String ADMIN = "ADMIN";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtServicio jwtServicio,
            UsuarioDetallesServicio usuarioDetallesServicio, ErroresSeguridad erroresSeguridad) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        // Públicas. Si /error no lo fuera, un fallo del servidor se vería como un 401 engañoso
                        .requestMatchers("/error", "/api/auth/**", "/api/publico/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/pagos/webhook").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/pagos/resultado").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Dueño y estilista
                        .requestMatchers(HttpMethod.GET, "/api/servicios", "/api/citas").hasAnyRole(DUENO, ESTILISTA)
                        .requestMatchers(HttpMethod.PATCH, "/api/citas/*/estado").hasAnyRole(DUENO, ESTILISTA)
                        // Solo el dueño
                        .requestMatchers("/api/salon/**", "/api/servicios/**", "/api/estilistas/**",
                                "/api/clientes/**", "/api/citas/**", "/api/solicitudes/**", "/api/pagos/**")
                        .hasRole(DUENO)
                        // Solo el administrador de la plataforma
                        .requestMatchers("/api/admin/**").hasRole(ADMIN)
                        .anyRequest().authenticated())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(erroresSeguridad)
                        .accessDeniedHandler(erroresSeguridad))
                .addFilterBefore(new JwtFiltro(jwtServicio, usuarioDetallesServicio),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
