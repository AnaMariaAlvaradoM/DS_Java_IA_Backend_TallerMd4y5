package com.salonia.security;

import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService customUserDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .authorizeHttpRequests(auth -> auth

                        // AUTENTICACIÓN PÚBLICA
                        .requestMatchers("/api/auth/**").permitAll()

                        // ENDPOINTS PÚBLICOS
                        .requestMatchers("/api/public/**").permitAll()

                        // WEBHOOK STRIPE
                        .requestMatchers("/api/pagos/webhook").permitAll()

                        // SWAGGER
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // CONSULTA PÚBLICA DE SERVICIOS
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/servicios/**"
                        ).permitAll()

                        // GESTIÓN DE SALONES
                        .requestMatchers("/api/salones/**")
                        .hasAnyRole("DUENO", "OWNER", "RECEPCIONISTA")

                        // GESTIÓN DE CLIENTES
                        .requestMatchers("/api/clientes/**")
                        .hasAnyRole(
                                "DUENO",
                                "OWNER",
                                "RECEPCIONISTA",
                                "ESTILISTA",
                                "STYLIST"
                        )

                        // GESTIÓN DE ESTILISTAS
                        .requestMatchers("/api/estilistas/**")
                        .hasAnyRole(
                                "DUENO",
                                "OWNER",
                                "RECEPCIONISTA",
                                "ESTILISTA",
                                "STYLIST"
                        )

                        // GESTIÓN DE CITAS
                        .requestMatchers("/api/citas/**")
                        .hasAnyRole(
                                "DUENO",
                                "OWNER",
                                "RECEPCIONISTA",
                                "ESTILISTA",
                                "STYLIST",
                                "CLIENTE"
                        )

                        // RESTO DE ENDPOINTS
                        .anyRequest().authenticated()
                )

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authenticationProvider(authenticationProvider())

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {

        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();

        provider.setUserDetailsService(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());

        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {

        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}