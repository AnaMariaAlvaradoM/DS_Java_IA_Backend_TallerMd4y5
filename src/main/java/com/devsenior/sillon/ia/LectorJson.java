package com.devsenior.sillon.ia;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.compartido.PasarelaException;

import tools.jackson.databind.json.JsonMapper;

/** Convierte la respuesta de la IA en un objeto JSON. Si no lo es: 502. */
@Component
public class LectorJson {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @SuppressWarnings("unchecked")
    public Map<String, Object> leerObjeto(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new PasarelaException("La IA devolvió una respuesta vacía");
        }
        try {
            Object valor = mapper.readValue(recortar(texto), Object.class);
            if (valor instanceof Map<?, ?> mapa) {
                return (Map<String, Object>) mapa;
            }
        } catch (RuntimeException e) {
            // cae al error de abajo
        }
        throw new PasarelaException("La IA no devolvió un JSON válido");
    }

    public String texto(Map<String, Object> objeto, String clave) {
        return objeto.get(clave) instanceof String s ? s : null;
    }

    public Boolean booleano(Map<String, Object> objeto, String clave) {
        Object v = objeto.get(clave);
        if (v instanceof Boolean b) {
            return b;
        }
        if (v instanceof String s && (s.equalsIgnoreCase("true") || s.equalsIgnoreCase("false"))) {
            return Boolean.valueOf(s);
        }
        return null;
    }

    /** Quita las vallas ```json que algunos modelos agregan. */
    private String recortar(String texto) {
        int inicio = texto.indexOf('{');
        int fin = texto.lastIndexOf('}');
        return inicio >= 0 && fin > inicio ? texto.substring(inicio, fin + 1) : texto.trim();
    }
}