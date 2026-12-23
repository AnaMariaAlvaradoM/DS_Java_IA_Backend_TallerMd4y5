package com.devsenior.sillon.ia.formato;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public final class ClaudeFormato {

    private ClaudeFormato() {
    }

    public record Peticion(
            String model,
            @JsonProperty("max_tokens") int maxTokens,
            String system,
            List<Mensaje> messages,
            Thinking thinking
    ) {
    }

    public record Mensaje(
            String role,
            String content
    ) {
    }

    public record Thinking(
            String type
    ) {
    }

    public record Respuesta(
            String id,
            String type,
            String role,
            List<BloqueContenido> content,
            String model,
            @JsonProperty("stop_reason") String stopReason,
            Uso usage
    ) {
    }

    public record BloqueContenido(
            String type,
            String text
    ) {
    }

    public record Uso(
            @JsonProperty("input_tokens") int inputTokens,
            @JsonProperty("output_tokens") int outputTokens
    ) {
    }
}
