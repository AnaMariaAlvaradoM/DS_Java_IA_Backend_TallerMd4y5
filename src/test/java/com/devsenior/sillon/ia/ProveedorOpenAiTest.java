package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.devsenior.sillon.compartido.ServicioIaNoDisponibleException;

import tools.jackson.databind.ObjectMapper;

class ProveedorOpenAiTest {

    private static final String URL = "http://localhost:9999/chat/completions";

    @Test
    void enviaLaPeticionEnFormatoOpenAiYLeeLosTokens() {
        RestClient.Builder constructor = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(constructor).build();
        ProveedorOpenAi proveedor = new ProveedorOpenAi(constructor.build(), propiedades("llave-gemini"),
                new ObjectMapper());

        servidor.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer llave-gemini"))
                .andExpect(content().json("""
                        {
                          "model": "gemini-2.0-flash",
                          "messages": [
                            {"role": "system", "content": "Eres Sillón"},
                            {"role": "user", "content": "Hola"}
                          ]
                        }
                        """, true))
                .andRespond(withSuccess("""
                        {
                          "choices": [{"message": {"content": "Hola cliente"}}],
                          "usage": {"prompt_tokens": 12, "completion_tokens": 5}
                        }
                        """, MediaType.APPLICATION_JSON));

        RespuestaProveedor respuesta = proveedor.responder(
                List.of(MensajeIa.sistema("Eres Sillón"), MensajeIa.usuario("Hola")));

        assertEquals("Hola cliente", respuesta.contenido());
        assertEquals("gemini", respuesta.factura().proveedor());
        assertEquals("gemini-2.0-flash", respuesta.factura().modelo());
        assertEquals(12, respuesta.factura().tokensEntrada());
        assertEquals(5, respuesta.factura().tokensSalida());
        assertEquals(new BigDecimal("0.000003"), respuesta.factura().costoEstimadoUsd());
        assertTrue(respuesta.factura().milisegundos() >= 0);
        servidor.verify();
    }

    @Test
    void responde503SiElProveedorPrincipalFalla() {
        RestClient.Builder constructor = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(constructor).build();
        ProveedorOpenAi proveedor = new ProveedorOpenAi(constructor.build(), propiedades("llave-gemini"),
                new ObjectMapper());

        servidor.expect(requestTo(URL)).andRespond(withServerError());

        ServicioIaNoDisponibleException ex = assertThrows(ServicioIaNoDisponibleException.class,
                () -> proveedor.responder(List.of(MensajeIa.usuario("Hola"))));

        assertEquals(503, ex.getCodigo());
        servidor.verify();
    }

    private IaProperties propiedades(String llave) {
        return new IaProperties(
                new IaProperties.Gemini(llave),
                new IaProperties.OpenAi(URL, "gemini-2.0-flash"),
                new IaProperties.Claude("", "http://localhost:9", "claude-sonnet-4-5"),
                20_000L);
    }
}
