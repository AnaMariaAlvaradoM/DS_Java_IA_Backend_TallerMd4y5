package com.devsenior.sillon.ia;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.compartido.RespuestaIaInvalidaException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class LectorJson {

    private final ObjectMapper objectMapper;

    public LectorJson(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode leer(String contenido) {
        String json = limpiar(contenido);
        try {
            JsonNode nodo = objectMapper.readTree(json);
            if (nodo == null || !nodo.isObject()) {
                throw new RespuestaIaInvalidaException("La IA no devolvió un objeto JSON válido");
            }
            return nodo;
        } catch (JacksonException ex) {
            throw new RespuestaIaInvalidaException("La IA devolvió un JSON inválido o incompleto");
        }
    }

    private String limpiar(String contenido) {
        if (contenido == null) {
            throw new RespuestaIaInvalidaException("La IA no devolvió contenido");
        }

        String texto = contenido.strip();
        if (texto.startsWith("\uFEFF")) {
            texto = texto.substring(1).strip();
        }
        if (texto.startsWith("```")) {
            int salto = texto.indexOf('\n');
            texto = salto >= 0 ? texto.substring(salto + 1) : "";
            if (texto.endsWith("```")) {
                texto = texto.substring(0, texto.length() - 3);
            }
            texto = texto.strip();
        }

        int inicio = texto.indexOf('{');
        int fin = texto.lastIndexOf('}');
        if (inicio >= 0 && fin > inicio) {
            texto = texto.substring(inicio, fin + 1);
        }
        if (texto.isBlank()) {
            throw new RespuestaIaInvalidaException("La IA no devolvió un JSON válido");
        }
        return texto;
    }
}
