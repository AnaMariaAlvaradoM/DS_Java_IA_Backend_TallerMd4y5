package com.devsenior.sillon.ia;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sillon.ia")
public record IaProperties(
        Gemini gemini,
        OpenAi openai,
        Claude claude,
        long tiempoMaximoMs
) {

    public record Gemini(String llave) {
    }

    public record OpenAi(String url, String modelo) {
    }

    public record Claude(String llave, String url, String modelo) {
    }
}
