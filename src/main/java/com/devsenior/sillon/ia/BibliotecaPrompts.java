package com.devsenior.sillon.ia;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Carga los prompts de src/main/resources/prompts y reemplaza sus variables, escritas {{asi}}. */
@Component
public class BibliotecaPrompts {

    private static final Pattern VARIABLE = Pattern.compile("\\{\\{(\\w+)}}");

    /** Reemplaza en una sola pasada: un valor que contenga {{otra}} se deja tal como viene. */
    public String cargar(String nombre, Map<String, String> variables) {
        return VARIABLE.matcher(leer(nombre)).replaceAll(variable -> {
            String valor = variables.get(variable.group(1));
            if (valor == null) {
                throw new IllegalStateException("Falta la variable " + variable.group(1) + " del prompt " + nombre);
            }
            return Matcher.quoteReplacement(valor);
        });
    }

    private static String leer(String nombre) {
        try {
            return new ClassPathResource("prompts/" + nombre + ".txt").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo leer el prompt " + nombre, ex);
        }
    }
}
