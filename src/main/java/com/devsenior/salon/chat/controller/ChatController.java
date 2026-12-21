package com.devsenior.salon.chat.controller;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.chat.dto.ChatRequest;
import com.devsenior.salon.chat.dto.ChatResponse;
import com.devsenior.salon.chat.service.ChatService;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/publico/salones/{slug}")
@Tag(
        name = "0 Público",
        description = "Catálogo, disponibilidad, reservas y chatbot público"
)
public class ChatController {

    private final ChatService chatService;

    public ChatController(
            ChatService chatService) {

        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public ChatResponse responder(
            @PathVariable
            String slug,
            @Valid
            @RequestBody
            ChatRequest request) {

        return chatService.responder(
                slug,
                request);
    }
}