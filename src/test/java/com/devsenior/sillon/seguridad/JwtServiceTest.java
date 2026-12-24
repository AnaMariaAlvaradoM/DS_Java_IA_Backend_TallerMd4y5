package com.devsenior.sillon.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.devsenior.sillon.usuario.Rol;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres-para-hmac";
    private static final ZoneId ZONA = ZoneId.of("America/Bogota");

    @Test
    void generaYValidaTokenConTodosLosClaims() {
        Clock relojFijo = Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZONA);
        JwtService jwtService = new JwtService(SECRETO, 60, relojFijo);
        UsuarioPrincipal principal = new UsuarioPrincipal(10L, 5L, "dueno@salon.co", "", Rol.DUENO, true);

        String token = jwtService.generarToken(principal);
        Optional<UsuarioPrincipal> resultado = jwtService.extraerPrincipal(token);

        assertTrue(resultado.isPresent());
        assertEquals(10L, resultado.get().getId());
        assertEquals(5L, resultado.get().getSalonId());
        assertEquals("dueno@salon.co", resultado.get().getEmail());
        assertEquals(Rol.DUENO, resultado.get().getRol());
        assertTrue(resultado.get().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DUENO")));
    }

    @Test
    void rechazaTokenExpiradoSegunRelojFijo() {
        Clock relojEmision = Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZONA);
        Clock relojExpirado = Clock.fixed(Instant.parse("2026-12-01T16:30:00Z"), ZONA);

        JwtService emisor = new JwtService(SECRETO, 60, relojEmision);
        JwtService validador = new JwtService(SECRETO, 60, relojExpirado);

        UsuarioPrincipal principal = new UsuarioPrincipal(10L, 5L, "dueno@salon.co", "", Rol.DUENO, true);
        String token = emisor.generarToken(principal);

        assertTrue(validador.extraerPrincipal(token).isEmpty());
    }

    @Test
    void rechazaTokenFirmadoConOtroSecretoOMalFormado() {
        Clock relojFijo = Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZONA);
        JwtService emisor = new JwtService(SECRETO, 60, relojFijo);
        JwtService otroValidador = new JwtService("otro-secreto-completamente-distinto-de-32-bytes", 60, relojFijo);

        UsuarioPrincipal principal = new UsuarioPrincipal(1L, 2L, "a@b.co", "", Rol.ESTILISTA, true);
        String token = emisor.generarToken(principal);

        assertTrue(otroValidador.extraerPrincipal(token).isEmpty());
        assertTrue(emisor.extraerPrincipal("token.invalido").isEmpty());
        assertTrue(emisor.extraerPrincipal(null).isEmpty());
    }
}
