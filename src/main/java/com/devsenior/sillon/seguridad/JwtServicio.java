package com.devsenior.sillon.seguridad;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.devsenior.sillon.usuario.Usuario;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/** Crea y valida los tokens de sesión. */
@Service
public class JwtServicio {

    private final SecretKey llave;
    private final long minutosExpiracion;
    private final Clock reloj;

    public JwtServicio(@Value("${sillon.jwt.secreto}") String secreto,
            @Value("${sillon.jwt.minutos-expiracion}") long minutosExpiracion, Clock reloj) {
        this.llave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.minutosExpiracion = minutosExpiracion;
        this.reloj = reloj;
    }

    public String crear(Usuario usuario) {
        Instant ahora = reloj.instant();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("rol", usuario.getRol().name())
                .claim("salonId", usuario.getSalon().getId())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(Duration.ofMinutes(minutosExpiracion))))
                .signWith(llave)
                .compact();
    }

    /** Devuelve el correo del token, o vacío si está vencido, alterado o mal formado. */
    public Optional<String> leerEmail(String token) {
        try {
            return Optional.ofNullable(Jwts.parser()
                    .verifyWith(llave)
                    .clock(() -> Date.from(reloj.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public long getMinutosExpiracion() {
        return minutosExpiracion;
    }
}
