package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.usuario.model.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Servicio encargado de generar, firmar y validar tokens JWT.
 */
@Service
public class ServicioJwt {

    private static final String CLAIM_ROL = "rol";
    private static final String CLAIM_SALON_ID = "salonId";

    private final String secreto;
    private final long expiracionMinutos;

    public ServicioJwt(
            @Value("${sillon.jwt.secreto}") String secreto,
            @Value("${sillon.jwt.expiracion-minutos:60}") long expiracionMinutos
    ) {
        this.secreto = secreto;
        this.expiracionMinutos = expiracionMinutos;
    }

    /**
     * Genera un token JWT firmado con el correo como sujeto y los claims de rol y salón.
     */
    public String generarToken(UsuarioPrincipal principal) {
        Instant ahora = Instant.now();
        Instant expiracion = ahora.plus(expiracionMinutos, ChronoUnit.MINUTES);

        return Jwts.builder()
                .subject(principal.getEmail())
                .claim(CLAIM_ROL, principal.getRol().name())
                .claim(CLAIM_SALON_ID, principal.getSalonId())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(expiracion))
                .signWith(claveFirma())
                .compact();
    }

    /**
     * Valida la firma, estructura y expiración de un token JWT.
     */
    public boolean esTokenValido(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            extraerClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public String extraerCorreo(String token) {
        return extraerClaims(token).getSubject();
    }

    public Rol extraerRol(String token) {
        String rol = extraerClaims(token).get(CLAIM_ROL, String.class);
        return Rol.valueOf(rol);
    }

    public Long extraerSalonId(String token) {
        return extraerClaims(token).get(CLAIM_SALON_ID, Long.class);
    }

    public long getExpiracionMinutos() {
        return expiracionMinutos;
    }

    private Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(claveFirma())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey claveFirma() {
        return Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }
}
