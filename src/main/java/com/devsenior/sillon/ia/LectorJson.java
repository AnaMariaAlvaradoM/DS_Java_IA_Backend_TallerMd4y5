package com.devsenior.sillon.ia;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.devsenior.sillon.compartido.PasarelaException;

import jakarta.validation.Validator;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** Lee el JSON que escribió la IA y lo valida con las anotaciones de su clase. Si no sirve, responde 502. */
@Component
public class LectorJson {

    private static final Logger log = LoggerFactory.getLogger(LectorJson.class);

    private final ObjectMapper objectMapper;
    private final Validator validator;

    public LectorJson(ObjectMapper objectMapper, Validator validator) {
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    /** La IA a veces rodea el JSON con texto o comillas de Markdown: se lee del primer { al último }. */
    public <T> T leer(String texto, Class<T> tipo) {
        int inicio = texto.indexOf('{');
        int fin = texto.lastIndexOf('}');
        if (inicio < 0 || fin < inicio) {
            throw noSirve("no trae un JSON");
        }
        T valor;
        try {
            valor = objectMapper.readValue(texto.substring(inicio, fin + 1), tipo);
        } catch (JacksonException ex) {
            throw noSirve("el JSON no se pudo leer");
        }
        if (!validator.validate(valor).isEmpty()) {
            throw noSirve("el JSON está incompleto o no cumple las reglas");
        }
        return valor;
    }

    private static PasarelaException noSirve(String motivo) {
        log.warn("Respuesta de la IA descartada: {}", motivo);
        return new PasarelaException("La IA respondió algo que no se pudo usar. Intente de nuevo");
    }
}
