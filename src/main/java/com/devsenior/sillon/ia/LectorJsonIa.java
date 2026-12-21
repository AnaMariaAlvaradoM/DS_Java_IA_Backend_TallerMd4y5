package com.devsenior.sillon.ia;

import com.devsenior.sillon.compartido.excepcion.PasarelaException;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Parsea y valida objetos JSON devueltos por los proveedores de IA usando Jackson 3.
 */
@Component
public class LectorJsonIa {

    private static final Pattern BLOQUE_MARKDOWN_INICIO = Pattern.compile("(?im)^\\s*```(?:json)?\\s*");
    private static final Pattern BLOQUE_MARKDOWN_FIN = Pattern.compile("(?m)\\s*```\\s*$");

    private final ObjectMapper objectMapper;

    public LectorJsonIa(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode leerObjeto(RespuestaIa respuesta, String... clavesObligatorias) {
        String contenido = respuesta != null ? respuesta.contenido() : null;
        return leerObjeto(contenido, clavesObligatorias);
    }

    public JsonNode leerObjeto(String textoCrudo, String... clavesObligatorias) {
        String json = extraerJsonObjeto(textoCrudo);
        try {
            JsonNode nodo = objectMapper.readTree(json);
            if (nodo == null || !nodo.isObject()) {
                throw new PasarelaException("La respuesta de la IA no contiene un objeto JSON válido");
            }
            validarClavesObligatorias(nodo, clavesObligatorias);
            return nodo;
        } catch (JacksonException ex) {
            throw new PasarelaException("Error al interpretar el JSON de la IA");
        }
    }

    public <T> T leer(RespuestaIa respuesta, Class<T> clase, String... clavesObligatorias) {
        String contenido = respuesta != null ? respuesta.contenido() : null;
        return leer(contenido, clase, clavesObligatorias);
    }

    public <T> T leer(String textoCrudo, Class<T> clase, String... clavesObligatorias) {
        JsonNode nodo = leerObjeto(textoCrudo, clavesObligatorias);
        try {
            T resultado = objectMapper.treeToValue(nodo, clase);
            if (resultado == null) {
                throw new PasarelaException("La respuesta JSON de la IA no pudo deserializarse");
            }
            return resultado;
        } catch (JacksonException ex) {
            throw new PasarelaException("Error al convertir la respuesta JSON de la IA");
        }
    }

    private String extraerJsonObjeto(String textoCrudo) {
        if (textoCrudo == null || textoCrudo.isBlank()) {
            throw new PasarelaException("La respuesta de la IA está vacía");
        }

        String limpio = BLOQUE_MARKDOWN_INICIO.matcher(textoCrudo.trim()).replaceAll("");
        limpio = BLOQUE_MARKDOWN_FIN.matcher(limpio).replaceAll("").trim();

        int inicio = limpio.indexOf('{');
        int fin = limpio.lastIndexOf('}');
        if (inicio == -1 || fin == -1 || inicio > fin) {
            throw new PasarelaException("No se encontró un objeto JSON válido en la respuesta de la IA");
        }
        return limpio.substring(inicio, fin + 1);
    }

    private void validarClavesObligatorias(JsonNode nodo, String... clavesObligatorias) {
        if (clavesObligatorias == null) {
            return;
        }
        for (String clave : clavesObligatorias) {
            if (!nodo.hasNonNull(clave)) {
                throw new PasarelaException("La respuesta de la IA no incluye la clave obligatoria: " + clave);
            }
        }
    }
}
