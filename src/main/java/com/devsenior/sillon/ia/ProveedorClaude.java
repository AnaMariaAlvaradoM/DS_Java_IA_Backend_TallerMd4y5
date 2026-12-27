package com.devsenior.sillon.ia;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;

/** Proveedor de respaldo: Claude, con su propio formato. */
@Component
@Order(2)
class ProveedorClaude extends ProveedorHttp {

    private static final String VERSION_API = "2023-06-01";
    /** Incluye lo que el modelo razona antes de responder, por eso es mayor que un mensaje corto. */
    private static final int MAXIMO_TOKENS_SALIDA = 2000;

    ProveedorClaude(RestClient clienteIa, IaPropiedades propiedades) {
        super(clienteIa, propiedades.claude());
    }

    @Override
    public String nombre() {
        return "claude";
    }

    @Override
    String ruta() {
        return "/messages";
    }

    @Override
    void ponerLlave(HttpHeaders cabeceras, String llave) {
        cabeceras.set("x-api-key", llave);
        cabeceras.set("anthropic-version", VERSION_API);
    }

    @Override
    Map<String, Object> cuerpo(String modelo, SolicitudIa solicitud) {
        return Map.of("model", modelo, "max_tokens", MAXIMO_TOKENS_SALIDA, "system", solicitud.instrucciones(),
                "messages", mensajes(solicitud));
    }

    /** La respuesta trae varios bloques: solo interesan los de texto, no los de razonamiento. */
    @Override
    Contenido leer(JsonNode respuesta) {
        JsonNode bloques = respuesta.path("content");
        if (!bloques.isArray()) {
            return null;
        }
        String texto = bloques.valueStream()
                .filter(bloque -> "text".equals(bloque.path("type").asString("")))
                .map(bloque -> bloque.path("text").asString(""))
                .collect(Collectors.joining());
        JsonNode uso = respuesta.path("usage");
        return new Contenido(texto, uso.path("input_tokens").asInt(0), uso.path("output_tokens").asInt(0));
    }
}
