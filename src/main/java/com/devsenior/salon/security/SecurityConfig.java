package com.devsenior.salon.security;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthFilter jwtAuthFilter) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))

                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR)
                        .permitAll()

                        .requestMatchers(
                                "/error",
                                "/auth/registro",
                                "/auth/login",
                                "/api/auth/registro",
                                "/api/auth/login",
                                "/api/publico/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/pagos/webhook")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/pagos/resultado")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/servicios")
                        .hasAnyRole(
                                "DUENO",
                                "ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/servicios")
                        .authenticated()

                        .requestMatchers(
                                "/api/admin/**")
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/pagos/suscripcion",
                                "/api/pagos/creditos")
                        .hasRole("DUENO")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/citas/*/recordatorio")
                        .hasRole("DUENO")

                        .anyRequest()
                        .authenticated())

                .addFilterBefore(
                        jwtAuthFilter,
                        UsernamePasswordAuthenticationFilter.class)

                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration)
            throws Exception {

        return configuration.getAuthenticationManager();
    }

    @Bean
    org.springframework.boot.web.servlet.FilterRegistrationBean<JwtAuthFilter>
    jwtFilterRegistration(JwtAuthFilter filter) {

        var registration =
                new org.springframework.boot.web.servlet.FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }
}