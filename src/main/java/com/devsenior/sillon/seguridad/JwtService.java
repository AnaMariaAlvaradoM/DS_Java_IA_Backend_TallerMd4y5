package com.devsenior.sillon.seguridad;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Firma y valida los JWT. El token lleva el correo como sujeto, y el rol y el salón como datos adicionales.
 */
@Service
public class JwtService {

    private final SecretKey clave;
    private final int expiraEnMinutos;
    private final Clock clock;

    public JwtService(@Value("${sillon.jwt.secreto}") String secreto,
                      @Value("${sillon.jwt.expira-en-minutos}") int expiraEnMinutos,
                      Clock clock) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiraEnMinutos = expiraEnMinutos;
        this.clock = clock;
    }

    public String generarToken(UsuarioPrincipal usuario) {
        Instant ahora = clock.instant();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("rol", usuario.getRol().name())
                .claim("salonId", usuario.getSalonId())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(Duration.ofMinutes(expiraEnMinutos))))
                .signWith(clave)
                .compact();
    }

    /**
     * Devuelve el correo del token, o lanza JwtException si el token está vencido, mal firmado o mal formado.
     */
    public String extraerEmail(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(clave)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        String email = claims.getSubject();
        if (email == null || email.isBlank()) {
            throw new JwtException("El token no tiene sujeto");
        }
        return email;
    }

    public int getExpiraEnMinutos() {
        return expiraEnMinutos;
    }
}
