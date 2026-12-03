package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.compartido.excepciones.ErrorResponse;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Configuration
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public SecurityConfig(
            JwtAuthFilter jwtAuthFilter,
            ObjectMapper objectMapper,
            Clock clock) {

        this.jwtAuthFilter = jwtAuthFilter;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http)
            throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth

                        // Rutas públicas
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


                        // Administración
                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")

                        // Servicios: dueño y estilista
                        .requestMatchers(HttpMethod.GET, "/api/servicios")
                        .hasAnyRole("DUENO", "ESTILISTA")

                        // Agenda: dueño y estilista
                        .requestMatchers(HttpMethod.GET, "/api/citas")
                        .hasAnyRole("DUENO", "ESTILISTA")

                        .requestMatchers(HttpMethod.PATCH, "/api/citas/*/estado")
                        .hasAnyRole("DUENO", "ESTILISTA")

                        // Rutas exclusivas del dueño
                        .requestMatchers(
                                "/api/salon/**",
                                "/api/servicios/**",
                                "/api/estilistas/**",
                                "/api/clientes/**",
                                "/api/citas/**",
                                "/api/pagos/**",
                                "/api/solicitudes/**"
                        ).hasRole("DUENO")

                        .anyRequest().denyAll()
                )

                // Manejo de errores de seguridad
                .exceptionHandling(ex -> ex

                        .authenticationEntryPoint((request, response, error) -> {
                            escribirError(
                                    response,
                                    HttpStatus.UNAUTHORIZED,
                                    "Autenticación requerida o token inválido"
                            );
                        })

                        .accessDeniedHandler((request, response, error) -> {
                            escribirError(
                                    response,
                                    HttpStatus.FORBIDDEN,
                                    "Permisos insuficientes"
                            );
                        })
                )

                // Sesión sin estado
                .sessionManagement(sm -> sm.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))

                // Filtro JWT
                .addFilterBefore(
                        jwtAuthFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    // Evitar el registro duplicado del filtro
    @Bean
    public FilterRegistrationBean<JwtAuthFilter> registroJwt(
            JwtAuthFilter filter) {

        var registro = new FilterRegistrationBean<>(filter);
        registro.setEnabled(false);

        return registro;
    }

    // Construir respuestas de error
    private void escribirError(
            HttpServletResponse response,
            HttpStatus estado,
            String mensaje) throws IOException {

        ErrorResponse error = new ErrorResponse(
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        );

        response.setStatus(estado.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        objectMapper.writeValue(
                response.getOutputStream(),
                error
        );
    }
}