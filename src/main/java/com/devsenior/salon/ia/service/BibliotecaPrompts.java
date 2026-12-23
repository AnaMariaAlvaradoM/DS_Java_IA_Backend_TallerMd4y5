package com.devsenior.salon.ia.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class BibliotecaPrompts {

    private static final String CARPETA_PROMPTS =
            "prompts/";

    public String cargar(
            String nombreArchivo) {

        validarNombreArchivo(nombreArchivo);

        ClassPathResource recurso =
                new ClassPathResource(
                        CARPETA_PROMPTS
                                + nombreArchivo);

        if (!recurso.exists()) {
            throw new IllegalStateException(
                    "No existe el prompt: "
                            + nombreArchivo);
        }

        try (var entrada =
                     recurso.getInputStream()) {

            return new String(
                    entrada.readAllBytes(),
                    StandardCharsets.UTF_8);

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "No se pudo leer el prompt: "
                            + nombreArchivo,
                    exception);
        }
    }

    public String cargarYReemplazar(
            String nombreArchivo,
            Map<String, String> variables) {

        String prompt =
                cargar(nombreArchivo);

        if (variables == null
                || variables.isEmpty()) {

            return prompt;
        }

        String resultado =
                prompt;

        for (Map.Entry<String, String> variable
                : variables.entrySet()) {

            String nombre =
                    variable.getKey();

            String valor =
                    variable.getValue();

            if (nombre == null
                    || nombre.isBlank()) {

                throw new IllegalArgumentException(
                        "El nombre de una variable "
                                + "del prompt no puede estar vacío");
            }

            String marcador =
                    "{{" + nombre + "}}";

            resultado =
                    resultado.replace(
                            marcador,
                            valor == null ? "" : valor);
        }

        validarMarcadoresPendientes(
                resultado,
                nombreArchivo);

        return resultado;
    }

    private void validarNombreArchivo(
            String nombreArchivo) {

        if (nombreArchivo == null
                || nombreArchivo.isBlank()) {

            throw new IllegalArgumentException(
                    "El nombre del prompt es obligatorio");
        }

        if (!nombreArchivo.endsWith(".txt")) {

            throw new IllegalArgumentException(
                    "El prompt debe ser un archivo .txt");
        }

        if (nombreArchivo.contains("..")
                || nombreArchivo.contains("/")
                || nombreArchivo.contains("\\")) {

            throw new IllegalArgumentException(
                    "El nombre del prompt no es válido");
        }
    }

    private void validarMarcadoresPendientes(
            String contenido,
            String nombreArchivo) {

        if (contenido.contains("{{")
                || contenido.contains("}}")) {

            throw new IllegalStateException(
                    "El prompt "
                            + nombreArchivo
                            + " conserva variables sin reemplazar");
        }
    }
}

