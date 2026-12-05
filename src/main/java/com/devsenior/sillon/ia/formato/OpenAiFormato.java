package com.devsenior.sillon.ia.formato;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public final class OpenAiFormato {

    private OpenAiFormato() {
    }

    public record Peticion(
            String model,
            List<MensajePeticion> messages,
            @JsonProperty("max_tokens") int maxTokens,
            double temperature
    ) {
    }

    public record MensajePeticion(
            String role,
            Object content
    ) {
    }

    public record ParteTexto(
            String type,
            String text
    ) {
        public static ParteTexto de(String text) {
            return new ParteTexto("text", text);
        }
    }

    public record ParteImagen(
            String type,
            @JsonProperty("image_url") ImagenUrl imageUrl
    ) {
        public static ParteImagen desdeDataUrl(String tipoArchivo, String base64) {
            return new ParteImagen("image_url", new ImagenUrl("data:" + tipoArchivo + ";base64," + base64));
        }
    }

    public record ImagenUrl(
            String url
    ) {
    }

    public record Mensaje(
            String role,
            String content
    ) {
    }

    public record Respuesta(
            String id,
            List<Opcion> choices,
            Uso usage
    ) {
    }

    public record Opcion(
            Mensaje message
    ) {
    }

    public record Uso(
            @JsonProperty("prompt_tokens") int promptTokens,
            @JsonProperty("completion_tokens") int completionTokens
    ) {
    }
}
