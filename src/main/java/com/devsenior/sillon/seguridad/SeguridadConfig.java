package com.devsenior.sillon.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtService jwtService,
                                                   UsuarioDetailsService usuarioDetailsService,
                                                   ManejadorErroresSeguridad manejadorErrores) throws Exception {
        JwtFiltro jwtFiltro = new JwtFiltro(jwtService, usuarioDetailsService);

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(manejadorErrores)
                        .accessDeniedHandler(manejadorErrores))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/**",
                                "/api/publico/**",
                                "/api/pagos/webhook",
                                "/api/pagos/webhook/**",
                                "/api/pagos/resultado",
                                "/api/pagos/resultado/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/webjars/**",
                                "/error")
                        .permitAll()
                        .requestMatchers("/api/salon", "/api/salon/**").hasRole("DUENO")
                        .requestMatchers(HttpMethod.POST, "/api/servicios", "/api/servicios/**").hasRole("DUENO")
                        .requestMatchers(HttpMethod.PUT, "/api/servicios", "/api/servicios/**").hasRole("DUENO")
                        .requestMatchers(HttpMethod.GET, "/api/servicios", "/api/servicios/**")
                        .hasAnyRole("DUENO", "ESTILISTA")
                        .requestMatchers("/api/estilistas", "/api/estilistas/**").hasRole("DUENO")
                        .requestMatchers("/api/clientes", "/api/clientes/**").hasRole("DUENO")
                        .requestMatchers(HttpMethod.POST, "/api/citas", "/api/citas/**").hasRole("DUENO")
                        .requestMatchers("/api/citas", "/api/citas/**").hasAnyRole("DUENO", "ESTILISTA")
                        .requestMatchers("/api/solicitudes", "/api/solicitudes/**").hasRole("DUENO")
                        .requestMatchers("/api/pagos/**").hasRole("DUENO")
                        .requestMatchers("/api/admin", "/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFiltro, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
