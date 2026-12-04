package com.devsenior.sillon.ia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Carga plantillas de prompts desde el classpath y sustituye variables con formato {@code {{variable}}}.
 */
@Component
public class BibliotecaPrompts {

    private static final Pattern PATRON_VARIABLE_PENDIENTE = Pattern.compile("\\{\\{[^}]+}}");

    public String cargar(String nombre) {
        return cargar(nombre, Collections.emptyMap());
    }

    public String cargar(String nombre, Map<String, String> variables) {
        String ruta = "prompts/" + nombre + ".txt";
        ClassPathResource recurso = new ClassPathResource(ruta);

        if (!recurso.exists()) {
            throw new IllegalStateException("El archivo de prompt no existe: " + ruta);
        }

        String contenido;
        try (InputStream entrada = recurso.getInputStream()) {
            contenido = new String(entrada.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            throw new IllegalStateException("Error al leer el archivo de prompt: " + ruta, ex);
        }

        if (variables != null) {
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                String marcador = "{{" + entry.getKey() + "}}";
                String valor = entry.getValue() != null ? entry.getValue() : "";
                contenido = contenido.replace(marcador, valor);
            }
        }

        if (PATRON_VARIABLE_PENDIENTE.matcher(contenido).find()) {
            throw new IllegalStateException("Quedan variables sin reemplazar en el prompt: " + nombre);
        }

        return contenido;
    }
}
