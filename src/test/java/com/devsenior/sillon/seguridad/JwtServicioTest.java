package com.devsenior.sillon.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;

class JwtServicioTest {

    private static final String SECRETO_PRUEBA = "clave-ficticia-solo-para-pruebas-unitarias-32b";
    private static final String OTRO_SECRETO = "otra-clave-ficticia-distinta-para-pruebas-32b!";
    private static final Instant INSTANTE_FIJO = Instant.parse("2026-10-20T13:00:00Z");
    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");

    private Clock relojFijo;
    private JwtServicio jwtServicio;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        relojFijo = Clock.fixed(INSTANTE_FIJO, ZONA_BOGOTA);
        jwtServicio = new JwtServicio(new JwtConfig(SECRETO_PRUEBA, 60), relojFijo);

        Salon salon = new Salon();
        salon.setId(1L);

        usuario = new Usuario();
        usuario.setId(10L);
        usuario.setEmail("camilo@navaja.co");
        usuario.setRol(Rol.DUENO);
        usuario.setSalon(salon);
    }

    @Test
    @DisplayName("Token generado con clave válida permite extraer el correo del usuario")
    void generarYExtraerEmail_tokenValido_retornaCorreo() {
        String token = jwtServicio.generar(usuario);

        Optional<String> email = jwtServicio.extraerEmail(token);

        assertTrue(email.isPresent());
        assertEquals("camilo@navaja.co", email.get());
        assertEquals(60L, jwtServicio.getExpiracionMinutos());
    }

    @Test
    @DisplayName("Token firmado con otra clave o malformado devuelve Optional vacío")
    void extraerEmail_firmaFalsaOBasura_retornaVacio() {
        JwtServicio otroJwt = new JwtServicio(new JwtConfig(OTRO_SECRETO, 60), relojFijo);
        String tokenAjeno = otroJwt.generar(usuario);

        assertTrue(jwtServicio.extraerEmail(tokenAjeno).isEmpty());
        assertTrue(jwtServicio.extraerEmail("token.mal.formado").isEmpty());
        assertTrue(jwtServicio.extraerEmail("").isEmpty());
    }

    @Test
    @DisplayName("Token vencido según el reloj del proyecto devuelve Optional vacío")
    void extraerEmail_tokenVencido_retornaVacio() {
        String token = jwtServicio.generar(usuario);

        Clock relojFuturo = Clock.offset(relojFijo, Duration.ofMinutes(61));
        JwtServicio validadorEnElFuturo = new JwtServicio(new JwtConfig(SECRETO_PRUEBA, 60), relojFuturo);

        assertTrue(validadorEnElFuturo.extraerEmail(token).isEmpty());
    }
}
