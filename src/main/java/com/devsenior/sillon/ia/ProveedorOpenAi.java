package com.devsenior.sillon.ia;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;

/** Proveedor principal: Gemini, que acepta el formato de OpenAI. */
@Component
@Order(1)
class ProveedorOpenAi extends ProveedorHttp {

    /** Refuerza el formato JSON que pide el prompt. El prompt debe describir el objeto. */
    private static final Map<String, String> SOLO_JSON = Map.of("type", "json_object");

    ProveedorOpenAi(RestClient clienteIa, IaPropiedades propiedades) {
        super(clienteIa, propiedades.openai());
    }

    @Override
    public String nombre() {
        return "gemini";
    }

    @Override
    String ruta() {
        return "/chat/completions";
    }

    @Override
    void ponerLlave(HttpHeaders cabeceras, String llave) {
        cabeceras.setBearerAuth(llave);
    }

    @Override
    Map<String, Object> cuerpo(String modelo, SolicitudIa solicitud) {
        List<Map<String, String>> mensajes = new ArrayList<>();
        mensajes.add(Map.of("role", "system", "content", solicitud.instrucciones()));
        mensajes.addAll(mensajes(solicitud));
        return Map.of("model", modelo, "messages", mensajes, "response_format", SOLO_JSON);
    }

    @Override
    Contenido leer(JsonNode respuesta) {
        JsonNode mensaje = respuesta.path("choices").path(0).path("message");
        if (!mensaje.isObject()) {
            return null;
        }
        JsonNode uso = respuesta.path("usage");
        return new Contenido(mensaje.path("content").asString(""), uso.path("prompt_tokens").asInt(0),
                uso.path("completion_tokens").asInt(0));
    }
}
