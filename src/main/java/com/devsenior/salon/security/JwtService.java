package com.devsenior.salon.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.usuarios.model.Usuario;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class JwtService {
    private static final long TOKEN_LIFETIME_SECONDS = 12 * 60 * 60;
    private static final String HEADER = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final ObjectMapper objectMapper;
    private final String secret;

    public JwtService(
            @Value("${jwt.secret}") String secret)  {
        this.objectMapper = new ObjectMapper();
        this.secret = secret;
    }

    public String issue(Usuario usuario) {
        try {
            long now = Instant.now().getEpochSecond();
            var payload = objectMapper.createObjectNode()
                    .put("sub", usuario.getId())
                    .put("email", usuario.getEmail())
                    .put("role", usuario.getRol().name())
                    .put("exp", now + TOKEN_LIFETIME_SECONDS);
            if (usuario.getSalon() != null) {
                payload.put("salonId", usuario.getSalon().getId());
            }
            String body = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = HEADER + "." + body;
            return signingInput + "." + Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(sign(signingInput));
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo emitir el token de autenticación", exception);
        }
    }

    public UsuarioAutenticado verify(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3 || !HEADER.equals(parts[0])) {
                throw new IllegalArgumentException("Invalid JWT");
            }
            String signingInput = parts[0] + "." + parts[1];
            byte[] expected = sign(signingInput);
            byte[] actual = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expected, actual)) {
                throw new IllegalArgumentException("Invalid JWT signature");
            }
            var claims = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            if (claims.path("exp").asLong(0) <= Instant.now().getEpochSecond()) {
                throw new IllegalArgumentException("Expired JWT");
            }
            long salonId = claims.path("salonId").asLong(0);
            return new UsuarioAutenticado(
                    claims.path("sub").asLong(),
                    claims.path("email").asText(),
                    com.devsenior.salon.usuarios.model.RolUsuario.valueOf(claims.path("role").asText()),
                    salonId == 0 ? null : salonId);
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Invalid or expired JWT", exception);
        }
    }

    private byte[] sign(String input) throws Exception {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Configura JWT_SECRET con al menos 32 caracteres aleatorios");
        }
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }
}
