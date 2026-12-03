package com.devsenior.sillon.ia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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
}
