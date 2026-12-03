package com.devsenior.sillon.ia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class BibliotecaPrompts {

    private static final Pattern NOMBRE_VALIDO = Pattern.compile("[a-zA-Z0-9_-]+");

    public String cargar(String nombre) {
        if (nombre == null || !NOMBRE_VALIDO.matcher(nombre).matches()) {
            throw new IllegalArgumentException("El nombre del prompt no es válido");
        }

        ClassPathResource recurso = new ClassPathResource("prompts/" + nombre + ".txt");
        if (!recurso.exists()) {
            throw new IllegalStateException("No existe el prompt: " + nombre);
        }

        try (InputStream entrada = recurso.getInputStream()) {
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo leer el prompt: " + nombre, ex);
        }
    }

    public String renderizar(String nombre, Map<String, String> variables) {
        String resultado = cargar(nombre);
        if (variables == null) {
            return resultado;
        }
        for (Map.Entry<String, String> variable : variables.entrySet()) {
            if (variable.getKey() == null || variable.getKey().isBlank()) {
                throw new IllegalArgumentException("El nombre de la variable del prompt no es válido");
            }
            String valor = variable.getValue() == null ? "" : variable.getValue();
            resultado = resultado.replace("{{" + variable.getKey() + "}}", valor);
        }
        return resultado;
    }
}
