package com.devsenior.sillon.ia;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.devsenior.sillon.compartido.ServicioIaNoDisponibleException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class ProveedorClaude implements ProveedorIa {

    private static final Logger log = LoggerFactory.getLogger(ProveedorClaude.class);
    private static final String PROVEEDOR = "claude";
    private static final String MODELO_POR_DEFECTO = "claude-sonnet-4-5";
    private static final String VERSION_API = "2023-06-01";
    private static final int MAX_TOKENS = 1024;
    private static final BigDecimal COSTO_ENTRADA_POR_MILLON = new BigDecimal("3.00");
    private static final BigDecimal COSTO_SALIDA_POR_MILLON = new BigDecimal("15.00");
    private static final BigDecimal MILLON = new BigDecimal("1000000");

    private final RestClient restClient;
    private final IaProperties propiedades;
    private final ObjectMapper objectMapper;

    public ProveedorClaude(RestClient restClient, IaProperties propiedades, ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.propiedades = propiedades;
        this.objectMapper = objectMapper;
    }

    @Override
    public RespuestaProveedor responder(List<MensajeIa> mensajes) {
        String url = url();
        String llave = llave();
        String modelo = modelo();
        long inicio = System.nanoTime();

        String sistema = mensajes.stream()
                .filter(mensaje -> mensaje.rol() == RolMensaje.SISTEMA)
                .map(MensajeIa::contenido)
                .collect(Collectors.joining("\n\n"));
        List<Map<String, String>> conversacion = mensajes.stream()
                .filter(mensaje -> mensaje.rol() != RolMensaje.SISTEMA)
                .map(this::mensajeApi)
                .toList();
        if (conversacion.isEmpty()) {
            throw new ServicioIaNoDisponibleException("No hay mensajes para enviar al proveedor de respaldo");
        }

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("model", modelo);
        cuerpo.put("max_tokens", MAX_TOKENS);
        if (!sistema.isBlank()) {
            cuerpo.put("system", sistema);
        }
        cuerpo.put("messages", conversacion);

        try {
            String respuesta = restClient.post()
                    .uri(url)
                    .header("x-api-key", llave)
                    .header("anthropic-version", VERSION_API)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .body(String.class);
            return interpretar(respuesta, modelo, inicio);
        } catch (RestClientException ex) {
            log.warn("El proveedor de respaldo de IA no respondió: {}", ex.getMessage());
            throw new ServicioIaNoDisponibleException("No se pudo contactar al proveedor de respaldo");
        } catch (JacksonException ex) {
            log.warn("El proveedor de respaldo de IA devolvió una respuesta ilegible: {}", ex.getMessage());
            throw new ServicioIaNoDisponibleException("El proveedor de respaldo devolvió una respuesta ilegible");
        }
    }

    private Map<String, String> mensajeApi(MensajeIa mensaje) {
        return Map.of("role", rolApi(mensaje.rol()), "content", mensaje.contenido());
    }

    private String rolApi(RolMensaje rol) {
        return rol == RolMensaje.ASISTENTE ? "assistant" : "user";
    }

    private RespuestaProveedor interpretar(String respuesta, String modelo, long inicio) {
        JsonNode raiz = objectMapper.readTree(respuesta);
        if (raiz == null || !raiz.isObject()) {
            throw new ServicioIaNoDisponibleException("El proveedor de respaldo devolvió una respuesta ilegible");
        }

        JsonNode contenido = raiz.path("content");
        if (!contenido.isArray() || contenido.isEmpty()) {
            throw new ServicioIaNoDisponibleException("El proveedor de respaldo no devolvió contenido");
        }

        StringBuilder texto = new StringBuilder();
        for (JsonNode parte : contenido) {
            String fragmento = parte.path("text").asString("");
            if (!fragmento.isBlank()) {
                if (!texto.isEmpty()) {
                    texto.append('\n');
                }
                texto.append(fragmento);
            }
        }
        String resultado = texto.toString().strip();
        if (resultado.isBlank()) {
            throw new ServicioIaNoDisponibleException("El proveedor de respaldo no devolvió contenido");
        }

        JsonNode uso = raiz.path("usage");
        int tokensEntrada = uso.path("input_tokens").asInt(0);
        int tokensSalida = uso.path("output_tokens").asInt(0);
        FacturaIa factura = new FacturaIa(PROVEEDOR, modelo, tokensEntrada, tokensSalida,
                calcularCosto(tokensEntrada, tokensSalida), milisegundos(inicio));
        return new RespuestaProveedor(resultado, factura);
    }

    private BigDecimal calcularCosto(int tokensEntrada, int tokensSalida) {
        BigDecimal entrada = BigDecimal.valueOf(tokensEntrada)
                .multiply(COSTO_ENTRADA_POR_MILLON)
                .divide(MILLON, 8, RoundingMode.HALF_UP);
        BigDecimal salida = BigDecimal.valueOf(tokensSalida)
                .multiply(COSTO_SALIDA_POR_MILLON)
                .divide(MILLON, 8, RoundingMode.HALF_UP);
        return entrada.add(salida).setScale(6, RoundingMode.HALF_UP);
    }

    private long milisegundos(long inicio) {
        return (System.nanoTime() - inicio) / 1_000_000;
    }

    private String url() {
        if (propiedades.claude() == null || esBlanco(propiedades.claude().url())) {
            log.warn("El proveedor de respaldo de IA no tiene URL configurada");
            throw new ServicioIaNoDisponibleException("El proveedor de respaldo no está configurado");
        }
        return propiedades.claude().url();
    }

    private String llave() {
        if (propiedades.claude() == null || esBlanco(propiedades.claude().llave())) {
            log.warn("El proveedor de respaldo de IA no tiene llave configurada");
            throw new ServicioIaNoDisponibleException("El proveedor de respaldo no está configurado");
        }
        return propiedades.claude().llave();
    }

    private String modelo() {
        if (propiedades.claude() == null || esBlanco(propiedades.claude().modelo())) {
            return MODELO_POR_DEFECTO;
        }
        return propiedades.claude().modelo();
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
