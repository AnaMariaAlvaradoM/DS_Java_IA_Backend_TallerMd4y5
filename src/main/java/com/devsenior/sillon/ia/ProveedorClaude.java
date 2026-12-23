package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.cliente.FabricaHttp;
import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.ProveedorIAException;
import com.devsenior.sillon.ia.formato.ClaudeFormato;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.stream.Collectors;

@Component
@Order(2)
@ConditionalOnProperty(prefix = "sillon.ia.claude", name = "url")
public class ProveedorClaude implements ProveedorIA {

    private final IaProperties.Proveedor config;
    private final int maxTokens;
    private final RestClient restClient;

    public ProveedorClaude(RestClient.Builder builder, IaProperties propiedades) {
        this.config = propiedades.claude();
        this.maxTokens = propiedades.maxTokens();
        String urlBase = config != null && config.url() != null ? config.url() : "http://localhost:11434";
        String llave = config != null && config.llave() != null ? config.llave() : "sin-configurar";

        this.restClient = builder
                .baseUrl(urlBase)
                .defaultHeader("x-api-key", llave)
                .defaultHeader("anthropic-version", "2023-06-01")
                .requestFactory(FabricaHttp.conTimeout(propiedades.timeoutSegundos()))
                .build();
    }

    @Override
    public String nombre() {
        return "claude";
    }

    @Override
    public RespuestaIA completar(String instrucciones, String mensaje) {
        ClaudeFormato.Peticion peticion = new ClaudeFormato.Peticion(
                config.modelo(),
                maxTokens,
                instrucciones,
                List.of(new ClaudeFormato.Mensaje("user", mensaje)),
                new ClaudeFormato.Thinking("disabled")
        );

        long inicio = System.currentTimeMillis();
        ClaudeFormato.Respuesta respuesta = enviar(peticion);
        long milisegundos = System.currentTimeMillis() - inicio;

        String texto = extraerTexto(respuesta);
        int tokensEntrada = respuesta.usage() == null ? 0 : respuesta.usage().inputTokens();
        int tokensSalida = respuesta.usage() == null ? 0 : respuesta.usage().outputTokens();

        return new RespuestaIA(texto, nombre(), config.modelo(), tokensEntrada, tokensSalida,
                config.calcularCosto(tokensEntrada, tokensSalida), milisegundos);
    }

    private ClaudeFormato.Respuesta enviar(ClaudeFormato.Peticion peticion) {
        try {
            return restClient.post()
                    .uri("/v1/messages")
                    .body(peticion)
                    .retrieve()
                    .body(ClaudeFormato.Respuesta.class);
        } catch (RestClientResponseException ex) {
            throw ProveedorIAException.desdeEstadoHttp(nombre(), ex.getStatusCode().value());
        } catch (ResourceAccessException ex) {
            throw new ProveedorIAException(nombre(), "sin conexión o tiempo agotado", false);
        }
    }

    private String extraerTexto(ClaudeFormato.Respuesta respuesta) {
        if (respuesta == null || respuesta.content() == null || respuesta.content().isEmpty()) {
            throw new ProveedorIAException(nombre(), "respuesta sin contenido", false);
        }

        String texto = respuesta.content().stream()
                .filter(bloque -> "text".equalsIgnoreCase(bloque.type()) && bloque.text() != null)
                .map(ClaudeFormato.BloqueContenido::text)
                .collect(Collectors.joining("\n"))
                .strip();

        if (texto.isBlank()) {
            throw new ProveedorIAException(nombre(), "respuesta vacía o sin bloques de texto", false);
        }

        return texto;
    }
}
