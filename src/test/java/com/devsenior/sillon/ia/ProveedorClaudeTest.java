package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.devsenior.sillon.compartido.ServicioIaNoDisponibleException;

import tools.jackson.databind.ObjectMapper;

class ProveedorClaudeTest {

    private static final String URL = "http://localhost:9/v1/messages";

    @Test
    void responde503SinLlaveConfigurada() {
        ProveedorClaude proveedor = new ProveedorClaude(RestClient.builder().build(),
                propiedades(""), new ObjectMapper());

        ServicioIaNoDisponibleException ex = assertThrows(ServicioIaNoDisponibleException.class,
                () -> proveedor.responder(List.of(MensajeIa.usuario("Hola"))));

        assertEquals(503, ex.getCodigo());
    }

    @Test
    void enviaLaPeticionEnFormatoClaudeYLeeLosTokens() {
        RestClient.Builder constructor = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(constructor).build();
        ProveedorClaude proveedor = new ProveedorClaude(constructor.build(),
                propiedades("llave-claude"), new ObjectMapper());

        servidor.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "llave-claude"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andExpect(content().json("""
                        {
                          "model": "claude-sonnet-4-5",
                          "max_tokens": 1024,
                          "system": "Eres Sillón",
                          "messages": [
                            {"role": "user", "content": "Hola"}
                          ]
                        }
                        """, true))
                .andRespond(withSuccess("""
                        {
                          "content": [{"type": "text", "text": "Hola cliente"}],
                          "usage": {"input_tokens": 11, "output_tokens": 4}
                        }
                        """, MediaType.APPLICATION_JSON));

        RespuestaProveedor respuesta = proveedor.responder(
                List.of(MensajeIa.sistema("Eres Sillón"), MensajeIa.usuario("Hola")));

        assertEquals("Hola cliente", respuesta.contenido());
        assertEquals("claude", respuesta.factura().proveedor());
        assertEquals("claude-sonnet-4-5", respuesta.factura().modelo());
        assertEquals(11, respuesta.factura().tokensEntrada());
        assertEquals(4, respuesta.factura().tokensSalida());
        assertEquals(new BigDecimal("0.000093"), respuesta.factura().costoEstimadoUsd());
        assertTrue(respuesta.factura().milisegundos() >= 0);
        servidor.verify();
    }

    private IaProperties propiedades(String llave) {
        return new IaProperties(
                new IaProperties.Gemini("llave-gemini"),
                new IaProperties.OpenAi("http://localhost:9999/chat/completions", "gemini-2.0-flash"),
                new IaProperties.Claude(llave, URL, "claude-sonnet-4-5"),
                20_000L);
    }
}
