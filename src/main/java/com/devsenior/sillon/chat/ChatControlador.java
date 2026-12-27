package com.devsenior.sillon.chat;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Ruta sin inicio de sesión: el salón se ubica por su slug. */
@Tag(name = "0 Público")
@RestController
@RequestMapping("/api/publico/salones/{slug}/chat")
public class ChatControlador {

    private final ChatbotServicio chatbotServicio;

    public ChatControlador(ChatbotServicio chatbotServicio) {
        this.chatbotServicio = chatbotServicio;
    }

    /** Gasta un crédito del salón. */
    @PostMapping
    public ChatRespuesta conversar(@PathVariable("slug") String slug, @Valid @RequestBody ChatPeticion peticion) {
        return chatbotServicio.conversar(slug, peticion);
    }
}
