package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.RespuestaIaInvalidaException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class LectorJsonIA {

    private final ObjectMapper objectMapper;

    public LectorJsonIA() {
        this(new ObjectMapper());
    }

    @Autowired(required = false)
    public LectorJsonIA(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    public <T> T leer(RespuestaIA respuesta, Class<T> claseDestino) {
        if (respuesta == null || respuesta.texto() == null) {
            throw new RespuestaIaInvalidaException("La respuesta de la IA no contiene texto");
        }

        String texto = respuesta.texto();
        int primerLlave = texto.indexOf('{');
        int ultimaLlave = texto.lastIndexOf('}');

        if (primerLlave == -1 || ultimaLlave == -1 || primerLlave > ultimaLlave) {
            throw new RespuestaIaInvalidaException("No se encontró un bloque JSON en la respuesta de la IA");
        }

        String json = texto.substring(primerLlave, ultimaLlave + 1);

        try {
            return objectMapper.readValue(json, claseDestino);
        } catch (JsonProcessingException ex) {
            throw new RespuestaIaInvalidaException("Error al procesar el JSON devuelto por la IA: " + ex.getMessage());
        }
    }
}
