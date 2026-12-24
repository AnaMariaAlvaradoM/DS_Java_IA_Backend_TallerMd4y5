package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

class ProveedorClaudeTest {

    private IaProperties properties;
    private MockRestServiceServer mockServer;
    private ProveedorClaude proveedor;

    @BeforeEach
    void setUp() {
        properties = new IaProperties();
        properties.setTimeoutSegundos(10);
        properties.setMaxTokens(1024);

        IaProperties.ProveedorConfig config = properties.getClaude();
        config.setUrl("http://localhost:11434");
        config.setModelo("qwen2.5:1.5b");
        config.setLlave("ollama");
        config.setPrecioEntradaMillon(BigDecimal.ZERO);
        config.setPrecioSalidaMillon(BigDecimal.ZERO);

        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        proveedor = new ProveedorClaude(properties, builder.build());
    }

    @Test
    void generaRespuestaValidaConBloquesDeTexto() {
        String jsonRespuesta = """
                {
                  "id": "msg_1",
                  "type": "message",
                  "role": "assistant",
                  "model": "qwen2.5:1.5b",
                  "content": [
                    { "type": "thinking", "text": null },
                    { "type": "text", "text": "{\\"respuesta\\": \\"Con gusto le ayudo\\", \\"escalar\\": false}" }
                  ],
                  "stop_reason": "end_turn",
                  "usage": {
                    "input_tokens": 50,
                    "output_tokens": 12
                  }
                }
                """;

        mockServer.expect(requestTo("http://localhost:11434/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "ollama"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andRespond(withSuccess(jsonRespuesta, MediaType.APPLICATION_JSON));

        RespuestaIa respuesta = proveedor.generar("Sistema", "Usuario", 256);

        mockServer.verify();
        assertTrue(proveedor.estaDisponible());
        assertEquals("claude", proveedor.nombre());
        assertNotNull(respuesta);
        assertEquals("{\"respuesta\": \"Con gusto le ayudo\", \"escalar\": false}", respuesta.contenido());
        assertEquals("claude", respuesta.factura().proveedor());
        assertEquals("qwen2.5:1.5b", respuesta.factura().modelo());
        assertEquals(50, respuesta.factura().tokensEntrada());
        assertEquals(12, respuesta.factura().tokensSalida());
        assertEquals(0, BigDecimal.ZERO.compareTo(respuesta.factura().costoEstimadoUsd()));
    }

    @Test
    void lanzaExcepcionCuandoNoHayBloquesDeTextoValidos() {
        String jsonRespuesta = """
                {
                  "id": "msg_2",
                  "content": [
                    { "type": "thinking", "text": "Pensando..." }
                  ]
                }
                """;

        mockServer.expect(requestTo("http://localhost:11434/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(jsonRespuesta, MediaType.APPLICATION_JSON));

        assertThrows(IllegalStateException.class, () -> proveedor.generar("Sistema", "Usuario", 256));
        mockServer.verify();
    }

    @Test
    void propagaErrorHttpSiRespaldoFalla() {
        mockServer.expect(requestTo("http://localhost:11434/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(HttpServerErrorException.class, () -> proveedor.generar("Sistema", "Usuario", 256));
        mockServer.verify();
    }
}
