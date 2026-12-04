package com.devsenior.sillon.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Date;

@Service
public class JwtService {

    // Atributos
    private final SecretKey clave;
    private final Clock clock;

    // tiempo de expiracion del token en milisegundos (1 hora)
    private final long expiracionMinutos;

    // Constructor
    public JwtService(
            @Value("${JWT_SECRETO}") String secreto,
            @Value("${sillon.jwt.expiracion-minutos}") long expiracionMinutos,
            Clock clock) {

        this.clave = Keys.hmacShaKeyFor(
                secreto.getBytes(StandardCharsets.UTF_8));

        this.expiracionMinutos = expiracionMinutos;
        this.clock = clock;
    }


    public String generarToken(String email, String rol, Long salonId) {

        Date ahora = Date.from(clock.instant());
        Date expira = new Date(
                ahora.getTime() + (expiracionMinutos * 60 * 1000L)
        );

        return Jwts.builder()
                .subject(email)
                .claim("rol", rol)
                .claim("salonId", salonId)
                .issuedAt(ahora)
                .expiration(expira)
                .signWith(clave)
                .compact();
    }

    public String extraerEmail(String token) {
        return parsearClaims(token).getSubject();
    }

    public boolean esValido(String token) {
        try {
            parsearClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parsearClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpiracionMinutos() {
        return expiracionMinutos;
    }
}