package com.devsenior.sillon.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** El JSON que debe responder la IA, según prompts/chatbot.txt. */
record RespuestaChatbot(@NotBlank String respuesta, @NotNull Boolean escalar) {
}
