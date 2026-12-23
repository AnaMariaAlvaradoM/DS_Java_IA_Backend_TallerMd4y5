package com.devsenior.sillon.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuración central de seguridad HTTP: sesión stateless, rutas públicas, roles y filtro JWT.
 */
@Configuration
@EnableWebSecurity
public class ConfiguracionSeguridad {

    private final FiltroAutenticacionJwt filtroAutenticacionJwt;
    private final ManejadorErroresSeguridad manejadorErroresSeguridad;

    public ConfiguracionSeguridad(
            FiltroAutenticacionJwt filtroAutenticacionJwt,
            ManejadorErroresSeguridad manejadorErroresSeguridad
    ) {
        this.filtroAutenticacionJwt = filtroAutenticacionJwt;
        this.manejadorErroresSeguridad = manejadorErroresSeguridad;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(manejadorErroresSeguridad)
                        .accessDeniedHandler(manejadorErroresSeguridad)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/**",
                                "/api/publico/**",
                                "/api/pagos/webhook",
                                "/api/pagos/resultado",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/error"
                        ).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/salon/**").hasRole("DUENO")
                        .requestMatchers("/api/estilistas/**").hasRole("DUENO")
                        .requestMatchers("/api/clientes/**").hasRole("DUENO")
                        .requestMatchers("/api/solicitudes/**").hasRole("DUENO")
                        .requestMatchers("/api/pagos/suscripcion", "/api/pagos/creditos").hasRole("DUENO")
                        .requestMatchers(HttpMethod.GET, "/api/servicios").hasAnyRole("DUENO", "ESTILISTA")
                        .requestMatchers(HttpMethod.POST, "/api/servicios").hasRole("DUENO")
                        .requestMatchers(HttpMethod.PUT, "/api/servicios/**").hasRole("DUENO")
                        .requestMatchers(HttpMethod.POST, "/api/citas").hasRole("DUENO")
                        .requestMatchers(HttpMethod.POST, "/api/citas/*/recordatorio").hasRole("DUENO")
                        .requestMatchers(HttpMethod.GET, "/api/citas").hasAnyRole("DUENO", "ESTILISTA")
                        .requestMatchers(HttpMethod.PATCH, "/api/citas/*/estado").hasAnyRole("DUENO", "ESTILISTA")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(filtroAutenticacionJwt, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
