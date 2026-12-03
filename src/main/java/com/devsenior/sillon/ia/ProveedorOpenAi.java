package com.devsenior.sillon.ia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.devsenior.sillon.compartido.ServicioIaNoDisponibleException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class ProveedorOpenAi implements ProveedorIa {

    private static final Logger log = LoggerFactory.getLogger(ProveedorOpenAi.class);
    private static final String PROVEEDOR = "gemini";
    private static final String MODELO_POR_DEFECTO = "gemini-2.0-flash";

    private final RestClient restClient;
    private final IaProperties propiedades;
    private final ObjectMapper objectMapper;

    public ProveedorOpenAi(RestClient restClient, IaProperties propiedades, ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.propiedades = propiedades;
        this.objectMapper = objectMapper;
    }

    @Override
    public RespuestaProveedor responder(List<MensajeIa> mensajes) {
        String url = url();
        String llave = llave();
        String modelo = modelo();

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("model", modelo);
        cuerpo.put("messages", mensajes.stream().map(this::mensajeApi).toList());

        try {
            String respuesta = restClient.post()
                    .uri(url)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + llave)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .body(String.class);
            return interpretar(respuesta);
        } catch (RestClientException ex) {
            log.warn("El proveedor principal de IA no respondió: {}", ex.getMessage());
            throw new ServicioIaNoDisponibleException("No se pudo contactar el proveedor de IA");
        } catch (JacksonException ex) {
            log.warn("El proveedor principal de IA devolvió una respuesta ilegible: {}", ex.getMessage());
            throw new ServicioIaNoDisponibleException("El proveedor de IA devolvió una respuesta ilegible");
        }
    }

    private Map<String, String> mensajeApi(MensajeIa mensaje) {
        return Map.of("role", rolApi(mensaje.rol()), "content", mensaje.contenido());
    }

    private String rolApi(RolMensaje rol) {
        return switch (rol) {
            case SISTEMA -> "system";
            case USUARIO -> "user";
            case ASISTENTE -> "assistant";
        };
    }

    private RespuestaProveedor interpretar(String respuesta) {
        JsonNode raiz = objectMapper.readTree(respuesta);
        if (raiz == null || !raiz.isObject()) {
            throw new ServicioIaNoDisponibleException("El proveedor de IA devolvió una respuesta ilegible");
        }

        JsonNode contenidoNodo = raiz.path("choices").path(0).path("message").path("content");
        if (contenidoNodo.isMissingNode() || contenidoNodo.isNull()) {
            throw new ServicioIaNoDisponibleException("El proveedor de IA no devolvió contenido");
        }
        String contenido = contenidoNodo.asString("").strip();
        if (contenido.isBlank()) {
            throw new ServicioIaNoDisponibleException("El proveedor de IA no devolvió contenido");
        }

        JsonNode uso = raiz.path("usage");
        FacturaIa factura = new FacturaIa(PROVEEDOR,
                uso.path("prompt_tokens").asInt(0),
                uso.path("completion_tokens").asInt(0));
        return new RespuestaProveedor(contenido, factura);
    }

    private String url() {
        if (propiedades.openai() == null || esBlanco(propiedades.openai().url())) {
            log.warn("El proveedor principal de IA no tiene URL configurada");
            throw new ServicioIaNoDisponibleException("El proveedor principal de IA no está configurado");
        }
        return propiedades.openai().url();
    }

    private String llave() {
        if (propiedades.gemini() == null || esBlanco(propiedades.gemini().llave())) {
            log.warn("El proveedor principal de IA no tiene llave configurada");
            throw new ServicioIaNoDisponibleException("El proveedor principal de IA no está configurado");
        }
        return propiedades.gemini().llave();
    }

    private String modelo() {
        if (propiedades.openai() == null || esBlanco(propiedades.openai().modelo())) {
            return MODELO_POR_DEFECTO;
        }
        return propiedades.openai().modelo();
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
