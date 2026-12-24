package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.FacturaIa;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Proveedor de respaldo compatible con la API Messages de Anthropic (Ollama / Claude simulado).
 */
@Component
public class ProveedorClaude implements ProveedorIa {

    private static final Logger log = LoggerFactory.getLogger(ProveedorClaude.class);
    private static final String LLAVE_SIN_CONFIGURAR = "sin-configurar";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final IaProperties properties;
    private final RestClient restClientIa;

    public ProveedorClaude(IaProperties properties, RestClient restClientIa) {
        this.properties = properties;
        this.restClientIa = restClientIa;
    }

    @Override
    public String nombre() {
        return "claude";
    }

    @Override
    public boolean estaDisponible() {
        IaProperties.ProveedorConfig config = properties.getClaude();
        return config != null
                && tieneTexto(config.getUrl())
                && tieneTexto(config.getModelo())
                && tieneLlaveValida(config.getLlave());
    }

    @Override
    public RespuestaIa generar(String promptSistema, String mensajeUsuario, int maxTokens) {
        IaProperties.ProveedorConfig config = properties.getClaude();
        if (config == null || !tieneTexto(config.getUrl()) || !tieneTexto(config.getModelo())
                || !tieneLlaveValida(config.getLlave())) {
            log.error("Proveedor de respaldo {} no está configurado correctamente", nombre());
            throw new IllegalStateException("Configuración incompleta para el proveedor " + nombre());
        }

        String url = resolverUrl(config.getUrl());
        PeticionClaude peticion = new PeticionClaude(
                config.getModelo(),
                maxTokens,
                promptSistema,
                new ThinkingClaude("disabled"),
                List.of(new MensajeClaude("user", mensajeUsuario))
        );

        long inicio = System.currentTimeMillis();
        RespuestaClaude respuesta;
        try {
            respuesta = restClientIa.post()
                    .uri(url)
                    .header("x-api-key", config.getLlave())
                    .header("anthropic-version", ANTHROPIC_VERSION)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(peticion)
                    .retrieve()
                    .body(RespuestaClaude.class);
        } catch (RestClientResponseException ex) {
            log.error("Fallo HTTP en proveedor de respaldo {}: código HTTP {}", nombre(), ex.getStatusCode().value());
            throw ex;
        } catch (ResourceAccessException ex) {
            log.error("Fallo de red o tiempo de espera en proveedor de respaldo {}: {}", nombre(), ex.getMessage());
            throw ex;
        }

        long milisegundos = System.currentTimeMillis() - inicio;

        if (respuesta == null || respuesta.content() == null || respuesta.content().isEmpty()) {
            log.error("Proveedor de respaldo {} devolvió una respuesta vacía", nombre());
            throw new IllegalStateException("Respuesta vacía o sin contenido del proveedor " + nombre());
        }

        String texto = respuesta.content().stream()
                .filter(bloque -> "text".equalsIgnoreCase(bloque.type()))
                .map(BloqueContenidoClaude::text)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("\n"))
                .trim();

        if (!tieneTexto(texto)) {
            log.error("Proveedor de respaldo {} devolvió bloques sin contenido textual válido", nombre());
            throw new IllegalStateException("Respuesta sin bloques de texto válidos del proveedor " + nombre());
        }

        int tokensEntrada = respuesta.usage() != null && respuesta.usage().inputTokens() != null
                ? respuesta.usage().inputTokens()
                : 0;
        int tokensSalida = respuesta.usage() != null && respuesta.usage().outputTokens() != null
                ? respuesta.usage().outputTokens()
                : 0;
        BigDecimal costoUsd = config.calcularCosto(tokensEntrada, tokensSalida);

        FacturaIa factura = new FacturaIa(
                nombre(),
                config.getModelo(),
                tokensEntrada,
                tokensSalida,
                costoUsd,
                milisegundos
        );
        return new RespuestaIa(texto, factura);
    }

    private String resolverUrl(String baseUrl) {
        String limpia = baseUrl.trim().replaceAll("/+$", "");
        return limpia.endsWith("/v1/messages") ? limpia : limpia + "/v1/messages";
    }

    private boolean tieneLlaveValida(String llave) {
        return tieneTexto(llave) && !LLAVE_SIN_CONFIGURAR.equalsIgnoreCase(llave.trim());
    }

    private boolean tieneTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    record PeticionClaude(
            String model,
            @JsonProperty("max_tokens") int maxTokens,
            String system,
            ThinkingClaude thinking,
            List<MensajeClaude> messages
    ) {
    }

    record ThinkingClaude(String type) {
    }

    record MensajeClaude(
            String role,
            String content
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RespuestaClaude(
            String id,
            String type,
            String role,
            String model,
            List<BloqueContenidoClaude> content,
            @JsonProperty("stop_reason") String stopReason,
            UsoClaude usage
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record BloqueContenidoClaude(
            String type,
            String text
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record UsoClaude(
            @JsonProperty("input_tokens") Integer inputTokens,
            @JsonProperty("output_tokens") Integer outputTokens
    ) {
    }
}
