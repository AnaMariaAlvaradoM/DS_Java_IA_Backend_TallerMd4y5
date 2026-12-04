package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.FacturaIa;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Proveedor principal compatible con la API Chat Completions de OpenAI (Gemini).
 */
@Component
public class ProveedorOpenAi implements ProveedorIa {

    private static final Logger log = LoggerFactory.getLogger(ProveedorOpenAi.class);
    private static final String LLAVE_SIN_CONFIGURAR = "sin-configurar";

    private final IaProperties properties;
    private final RestClient restClientIa;

    public ProveedorOpenAi(IaProperties properties, RestClient restClientIa) {
        this.properties = properties;
        this.restClientIa = restClientIa;
    }

    @Override
    public String nombre() {
        return "openai";
    }

    @Override
    public boolean estaDisponible() {
        IaProperties.ProveedorConfig config = properties.getOpenai();
        return config != null
                && tieneTexto(config.getUrl())
                && tieneTexto(config.getModelo())
                && tieneLlaveValida(config.getLlave());
    }

    @Override
    public RespuestaIa generar(String promptSistema, String mensajeUsuario, int maxTokens) {
        IaProperties.ProveedorConfig config = properties.getOpenai();
        if (config == null || !tieneLlaveValida(config.getLlave())) {
            log.error("Proveedor {} sin llave válida configurada; se activará el respaldo", nombre());
            throw new IllegalStateException("Llave no configurada para el proveedor " + nombre());
        }
        if (!tieneTexto(config.getUrl()) || !tieneTexto(config.getModelo())) {
            log.error("Proveedor {} sin URL o modelo configurado", nombre());
            throw new IllegalStateException("URL o modelo no configurado para el proveedor " + nombre());
        }

        String url = resolverUrl(config.getUrl());
        PeticionOpenAi peticion = new PeticionOpenAi(
                config.getModelo(),
                List.of(
                        new MensajeOpenAi("system", promptSistema),
                        new MensajeOpenAi("user", mensajeUsuario)
                ),
                maxTokens
        );

        long inicio = System.currentTimeMillis();
        RespuestaOpenAi respuesta;
        try {
            respuesta = restClientIa.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + config.getLlave())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(peticion)
                    .retrieve()
                    .body(RespuestaOpenAi.class);
        } catch (RestClientResponseException ex) {
            int codigo = ex.getStatusCode().value();
            if (codigo == 400 || codigo == 401 || codigo == 403 || codigo == 404) {
                log.error("Error de configuración al invocar proveedor {}: código HTTP {}", nombre(), codigo);
            } else {
                log.warn("Error temporal al invocar proveedor {}: código HTTP {}", nombre(), codigo);
            }
            throw ex;
        } catch (ResourceAccessException ex) {
            log.warn("Error de red o tiempo de espera al invocar proveedor {}: {}", nombre(), ex.getMessage());
            throw ex;
        }

        long milisegundos = System.currentTimeMillis() - inicio;

        if (respuesta == null || respuesta.choices() == null || respuesta.choices().isEmpty()) {
            throw new IllegalStateException("Respuesta vacía o sin elecciones del proveedor " + nombre());
        }

        MensajeOpenAi mensaje = respuesta.choices().get(0).message();
        String texto = mensaje != null ? mensaje.content() : null;
        if (!tieneTexto(texto)) {
            throw new IllegalStateException("Respuesta sin contenido textual del proveedor " + nombre());
        }

        int tokensEntrada = respuesta.usage() != null ? respuesta.usage().promptTokens() : 0;
        int tokensSalida = respuesta.usage() != null ? respuesta.usage().completionTokens() : 0;
        BigDecimal costoUsd = config.calcularCosto(tokensEntrada, tokensSalida);

        FacturaIa factura = new FacturaIa(
                nombre(),
                config.getModelo(),
                tokensEntrada,
                tokensSalida,
                costoUsd,
                milisegundos
        );
        return new RespuestaIa(texto.trim(), factura);
    }

    private String resolverUrl(String baseUrl) {
        String limpia = baseUrl.trim().replaceAll("/+$", "");
        return limpia.endsWith("/chat/completions") ? limpia : limpia + "/chat/completions";
    }

    private boolean tieneLlaveValida(String llave) {
        return tieneTexto(llave) && !LLAVE_SIN_CONFIGURAR.equalsIgnoreCase(llave.trim());
    }

    private boolean tieneTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    record PeticionOpenAi(
            String model,
            List<MensajeOpenAi> messages,
            @JsonProperty("max_tokens") Integer maxTokens
    ) {
    }

    record MensajeOpenAi(
            String role,
            String content
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RespuestaOpenAi(
            String id,
            String model,
            List<EleccionOpenAi> choices,
            UsoOpenAi usage
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record EleccionOpenAi(
            int index,
            MensajeOpenAi message,
            @JsonProperty("finish_reason") String finishReason
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record UsoOpenAi(
            @JsonProperty("prompt_tokens") int promptTokens,
            @JsonProperty("completion_tokens") int completionTokens,
            @JsonProperty("total_tokens") int totalTokens
    ) {
    }
}
