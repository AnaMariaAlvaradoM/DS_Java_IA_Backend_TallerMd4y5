package com.devsenior.sillon.seguridad;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.devsenior.sillon.usuario.Rol;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class ServicioJwt {

    private final SecretKey llave;
    private final long expiracionMinutos;
    private final Clock reloj;

    public ServicioJwt(@Value("${sillon.jwt.secreto}") String secreto,
                       @Value("${sillon.jwt.expiracion-minutos}") long expiracionMinutos, Clock reloj) {
        this.llave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMinutos = expiracionMinutos;
        this.reloj = reloj;
    }

    public long getExpiracionMinutos() {
        return expiracionMinutos;
    }

    public String generar(Long usuarioId, Long salonId, String email, Rol rol) {
        Instant ahora = reloj.instant();
        return Jwts.builder()
                .subject(email)
                .claim("rol", rol.name())
                .claim("salonId", salonId)
                .claim("usuarioId", usuarioId)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(Duration.ofMinutes(expiracionMinutos))))
                .signWith(llave)
                .compact();
    }

    public boolean esValido(String token) {
        try {
            leer(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String emailDe(String token) {
        return leer(token).getSubject();
    }

    private io.jsonwebtoken.Claims leer(String token) {
        return Jwts.parser().verifyWith(llave).build().parseSignedClaims(token).getPayload();
    }
}
