package com.devsenior.sillon.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.devsenior.sillon.compartido.ErrorRespuesta;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/**
 * Reglas de acceso: exactamente la tabla de roles y permisos de la SPEC. Sesión sin estado, CSRF
 * deshabilitado y respuestas 401/403 con el formato único de error.
 */
@Configuration
public class SecurityConfig {

    private static final String DUENO = "DUENO";
    private static final String ESTILISTA = "ESTILISTA";
    private static final String ADMIN = "ADMIN";

    private final JwtAuthFilter jwtAuthFilter;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter, ObjectMapper objectMapper, Clock clock) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/api/publico/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/pagos/webhook").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/pagos/resultado").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/admin/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/servicios").hasAnyRole(DUENO, ESTILISTA)
                        .requestMatchers("/api/servicios/**").hasRole(DUENO)
                        .requestMatchers(HttpMethod.GET, "/api/citas").hasAnyRole(DUENO, ESTILISTA)
                        .requestMatchers(HttpMethod.PATCH, "/api/citas/*/estado").hasAnyRole(DUENO, ESTILISTA)
                        .requestMatchers("/api/citas/**").hasRole(DUENO)
                        .requestMatchers("/api/salon/**", "/api/estilistas/**", "/api/clientes/**",
                                "/api/pagos/**", "/api/solicitudes/**").hasRole(DUENO)
                        .anyRequest().authenticated())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint((request, response, ex) -> escribirError(response,
                                HttpStatus.UNAUTHORIZED, "Debe iniciar sesión: falta el token o no es válido"))
                        .accessDeniedHandler((request, response, ex) -> escribirError(response,
                                HttpStatus.FORBIDDEN, "Su rol no tiene permiso para esta acción")))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * El filtro ya está dentro de la cadena de seguridad: se desactiva su registro automático para que no
     * se ejecute dos veces.
     */
    @Bean
    public FilterRegistrationBean<JwtAuthFilter> registroJwtAuthFilter(JwtAuthFilter filtro) {
        FilterRegistrationBean<JwtAuthFilter> registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false);
        return registro;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private void escribirError(HttpServletResponse response, HttpStatus estado, String mensaje) throws IOException {
        ErrorRespuesta error = new ErrorRespuesta(estado.value(), estado.getReasonPhrase(), mensaje,
                LocalDateTime.now(clock));
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(error));
    }
}
