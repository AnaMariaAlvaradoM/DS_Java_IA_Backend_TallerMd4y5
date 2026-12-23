package com.devsenior.salon.ia.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Component;

@Component
public class LectorJsonIa {

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    public JsonNode leerObjeto(
            String contenido) {

        String json =
                limpiarContenido(contenido);

        try {
            JsonNode nodo =
                    objectMapper.readTree(json);

            if (nodo == null
                    || !nodo.isObject()) {

                throw new IllegalStateException(
                        "La IA no devolvió un objeto JSON");
            }

            return nodo;

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "La IA devolvió un JSON inválido",
                    exception);
        }
    }

    public String leerTextoObligatorio(
            JsonNode objeto,
            String clave) {

        validarObjetoYClave(
                objeto,
                clave);

        JsonNode valor =
                objeto.get(clave);

        if (valor == null
                || !valor.isTextual()
                || valor.asText().isBlank()) {

            throw new IllegalStateException(
                    "La respuesta de la IA debe incluir "
                            + "la clave de texto '"
                            + clave
                            + "'");
        }

        return valor.asText().trim();
    }

    public boolean leerBooleanoObligatorio(
            JsonNode objeto,
            String clave) {

        validarObjetoYClave(
                objeto,
                clave);

        JsonNode valor =
                objeto.get(clave);

        if (valor == null
                || !valor.isBoolean()) {

            throw new IllegalStateException(
                    "La respuesta de la IA debe incluir "
                            + "la clave booleana '"
                            + clave
                            + "'");
        }

        return valor.asBoolean();
    }

    public void exigirClavesExactas(
            JsonNode objeto,
            String... clavesEsperadas) {

        if (objeto == null
                || !objeto.isObject()) {

            throw new IllegalArgumentException(
                    "Se esperaba un objeto JSON");
        }

        if (clavesEsperadas == null
                || clavesEsperadas.length == 0) {

            throw new IllegalArgumentException(
                    "Debes indicar al menos una clave esperada");
        }

        if (objeto.size()
                != clavesEsperadas.length) {

            throw new IllegalStateException(
                    "La respuesta de la IA contiene "
                            + "claves adicionales o faltantes");
        }

        for (String clave : clavesEsperadas) {

            if (clave == null
                    || clave.isBlank()) {

                throw new IllegalArgumentException(
                        "Las claves esperadas no pueden estar vacías");
            }

            if (!objeto.has(clave)) {

                throw new IllegalStateException(
                        "La respuesta de la IA no contiene "
                                + "la clave obligatoria '"
                                + clave
                                + "'");
            }
        }
    }

    private String limpiarContenido(
            String contenido) {

        if (contenido == null
                || contenido.isBlank()) {

            throw new IllegalArgumentException(
                    "El contenido de la IA no puede estar vacío");
        }

        String limpio =
                contenido.trim();

        if (limpio.startsWith("```json")) {

            limpio =
                    limpio.substring(
                            "```json".length());

        } else if (limpio.startsWith("```")) {

            limpio =
                    limpio.substring(
                            "```".length());
        }

        if (limpio.endsWith("```")) {

            limpio =
                    limpio.substring(
                            0,
                            limpio.length() - 3);
        }

        limpio =
                limpio.trim();

        if (limpio.isBlank()) {

            throw new IllegalStateException(
                    "La IA no devolvió contenido JSON");
        }

        return limpio;
    }

    private void validarObjetoYClave(
            JsonNode objeto,
            String clave) {

        if (objeto == null
                || !objeto.isObject()) {

            throw new IllegalArgumentException(
                    "Se esperaba un objeto JSON");
        }

        if (clave == null
                || clave.isBlank()) {

            throw new IllegalArgumentException(
                    "La clave JSON es obligatoria");
        }
    }
}