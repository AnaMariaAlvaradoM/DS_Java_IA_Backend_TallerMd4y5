package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

class ProveedorOpenAiTest {

    private IaProperties properties;
    private MockRestServiceServer mockServer;
    private ProveedorOpenAi proveedor;

    @BeforeEach
    void setUp() {
        properties = new IaProperties();
        properties.setTimeoutSegundos(10);
        properties.setMaxTokens(1024);

        IaProperties.ProveedorConfig config = properties.getOpenai();
        config.setUrl("http://localhost:9999/simulador/v1");
        config.setModelo("gemini-2.5-flash");
        config.setLlave("llave-prueba");
        config.setPrecioEntradaMillon(new BigDecimal("0.30"));
        config.setPrecioSalidaMillon(new BigDecimal("2.50"));

        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        proveedor = new ProveedorOpenAi(properties, builder.build());
    }

    @Test
    void usaUrlDinamicaYConstruyeRespuestaConFactura() {
        String jsonRespuesta = """
                {
                  "id": "chatcmpl-1",
                  "model": "gemini-2.5-flash",
                  "choices": [
                    {
                      "index": 0,
                      "message": {
                        "role": "assistant",
                        "content": "{\\"mensaje\\": \\"Recordatorio listo\\"}"
                      },
                      "finish_reason": "stop"
                    }
                  ],
                  "usage": {
                    "prompt_tokens": 1000,
                    "completion_tokens": 200,
                    "total_tokens": 1200
                  }
                }
                """;

        mockServer.expect(requestTo("http://localhost:9999/simulador/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer llave-prueba"))
                .andRespond(withSuccess(jsonRespuesta, MediaType.APPLICATION_JSON));

        RespuestaIa respuesta = proveedor.generar("Sistema", "Usuario", 512);

        mockServer.verify();
        assertTrue(proveedor.estaDisponible());
        assertEquals("openai", proveedor.nombre());
        assertNotNull(respuesta);
        assertEquals("{\"mensaje\": \"Recordatorio listo\"}", respuesta.contenido());
        assertEquals("openai", respuesta.factura().proveedor());
        assertEquals("gemini-2.5-flash", respuesta.factura().modelo());
        assertEquals(1000, respuesta.factura().tokensEntrada());
        assertEquals(200, respuesta.factura().tokensSalida());
        assertEquals(0, new BigDecimal("0.00080000").compareTo(respuesta.factura().costoEstimadoUsd()));
    }

    @Test
    void llamaAlServidorSinAuthorizationCuandoLlaveEsSinConfigurar() {
        properties.getOpenai().setLlave("sin-configurar");

        String jsonRespuesta = """
                {
                  "id": "chatcmpl-sim",
                  "model": "gemini-2.5-flash",
                  "choices": [
                    {
                      "index": 0,
                      "message": {
                        "role": "assistant",
                        "content": "{\\"mensaje\\": \\"Respuesta simulada\\"}"
                      }
                    }
                  ],
                  "usage": {
                    "prompt_tokens": 20,
                    "completion_tokens": 10,
                    "total_tokens": 30
                  }
                }
                """;

        mockServer.expect(requestTo("http://localhost:9999/simulador/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(headerDoesNotExist("Authorization"))
                .andRespond(withSuccess(jsonRespuesta, MediaType.APPLICATION_JSON));

        assertTrue(proveedor.estaDisponible());
        RespuestaIa respuesta = proveedor.generar("Sistema", "Usuario", 512);
        mockServer.verify();
        assertEquals("{\"mensaje\": \"Respuesta simulada\"}", respuesta.contenido());
    }

    @Test
    void deserializaRespuestaDeIaSimuladaSinModelNiTotalTokens() {
        properties.getOpenai().setLlave("sin-configurar");

        String jsonSimulada = """
                {
                  "id": "simulada",
                  "object": "chat.completion",
                  "choices": [
                    {
                      "index": 0,
                      "message": {
                        "role": "assistant",
                        "content": "{\\"respuesta\\": \\"El corte clásico cuesta $35.000.\\", \\"escalar\\": false}"
                      },
                      "finish_reason": "stop"
                    }
                  ],
                  "usage": {
                    "prompt_tokens": 90,
                    "completion_tokens": 18
                  }
                }
                """;

        mockServer.expect(requestTo("http://localhost:9999/simulador/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(jsonSimulada, MediaType.APPLICATION_JSON));

        RespuestaIa respuesta = proveedor.generar("Sistema", "Usuario", 512);

        mockServer.verify();
        assertEquals(90, respuesta.factura().tokensEntrada());
        assertEquals(18, respuesta.factura().tokensSalida());
    }

    @Test
    void propagaErrorHttpParaActivarFallback() {
        mockServer.expect(requestTo("http://localhost:9999/simulador/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThrows(HttpClientErrorException.class, () -> proveedor.generar("Sistema", "Usuario", 512));
        mockServer.verify();
    }

    @Test
    void propagaError5xxYErrorDeRedParaActivarFallback() {
        mockServer.expect(requestTo("http://localhost:9999/simulador/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThrows(HttpServerErrorException.class, () -> proveedor.generar("Sistema", "Usuario", 512));
        mockServer.verify();

        mockServer.reset();
        mockServer.expect(requestTo("http://localhost:9999/simulador/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThrows(ResourceAccessException.class, () -> proveedor.generar("Sistema", "Usuario", 512));
        mockServer.verify();
    }
}
