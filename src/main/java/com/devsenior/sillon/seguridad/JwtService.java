package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.usuario.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Servicio para generar y validar tokens JWT firmados con HMAC-SHA.
 */
@Service
public class JwtService {

    private final SecretKey clave;
    private final long expiracionMinutos;
    private final Clock clock;

    public JwtService(
            @Value("${sillon.jwt.secreto}") String secreto,
            @Value("${sillon.jwt.expiracion-minutos:1440}") long expiracionMinutos,
            Clock clock
    ) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMinutos = expiracionMinutos;
        this.clock = clock;
    }

    /**
     * Genera un token JWT firmado con el correo como sujeto y los claims del salón y rol.
     */
    public String generarToken(UsuarioPrincipal principal) {
        Instant ahora = clock.instant();
        Instant expiracion = ahora.plus(expiracionMinutos, ChronoUnit.MINUTES);

        return Jwts.builder()
                .subject(principal.getEmail())
                .claim("rol", principal.getRol().name())
                .claim("salonId", principal.getSalonId())
                .claim("usuarioId", principal.getId())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(expiracion))
                .signWith(clave)
                .compact();
    }

    /**
     * Valida la firma y expiración del token y reconstruye el {@link UsuarioPrincipal} desde sus claims.
     */
    public Optional<UsuarioPrincipal> extraerPrincipal(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String email = claims.getSubject();
            String rolTexto = claims.get("rol", String.class);
            Number salonId = claims.get("salonId", Number.class);
            Number usuarioId = claims.get("usuarioId", Number.class);

            if (email == null || rolTexto == null || salonId == null || usuarioId == null) {
                return Optional.empty();
            }

            Rol rol = Rol.valueOf(rolTexto);
            return Optional.of(new UsuarioPrincipal(
                    usuarioId.longValue(),
                    salonId.longValue(),
                    email,
                    "",
                    rol,
                    true
            ));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public long getExpiracionMinutos() {
        return expiracionMinutos;
    }
}
