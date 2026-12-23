package com.devsenior.sillon.seguridad;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManejadorErroresSeguridadTest {

    private static final Clock RELOJ_FIJO = Clock.fixed(
            Instant.parse("2026-10-20T15:30:45Z"),
            ZoneId.of("America/Bogota")
    );

    private ObjectMapper objectMapper;
    private ManejadorErroresSeguridad manejador;

    @BeforeEach
    void configurar() {
        objectMapper = JsonMapper.builder().build();
        manejador = new ManejadorErroresSeguridad(objectMapper, RELOJ_FIJO);
    }

    @Test
    void commenceDebeResponder401ConFormatoUnicoDeError() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        manejador.commence(request, response, new InsufficientAuthenticationException("Sin token"));

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));

        JsonNode json = objectMapper.readTree(response.getContentAsString());
        assertEquals(401, json.get("codigo").asInt());
        assertEquals("Unauthorized", json.get("error").asString());
        assertEquals("No estás autenticado o el token es inválido.", json.get("mensaje").asString());
        assertEquals("2026-10-20T10:30:45", json.get("fecha").asString());
    }

    @Test
    void handleDebeResponder403ConFormatoUnicoDeError() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        manejador.handle(request, response, new AccessDeniedException("Sin permiso"));

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));

        JsonNode json = objectMapper.readTree(response.getContentAsString());
        assertEquals(403, json.get("codigo").asInt());
        assertEquals("Forbidden", json.get("error").asString());
        assertEquals("No tienes permisos para acceder a este recurso.", json.get("mensaje").asString());
        assertEquals("2026-10-20T10:30:45", json.get("fecha").asString());
    }
}
