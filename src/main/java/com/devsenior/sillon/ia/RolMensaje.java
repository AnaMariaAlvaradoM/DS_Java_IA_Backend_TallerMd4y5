package com.devsenior.sillon.ia;

public enum RolMensaje {
    CLIENTE("user"),
    ASISTENTE("assistant");

    private final String nombreApi;

    RolMensaje(String nombreApi) {
        this.nombreApi = nombreApi;
    }

    /** Gemini (formato OpenAI) y Claude usan los mismos nombres para estos dos roles. */
    String nombreApi() {
        return nombreApi;
    }
}
