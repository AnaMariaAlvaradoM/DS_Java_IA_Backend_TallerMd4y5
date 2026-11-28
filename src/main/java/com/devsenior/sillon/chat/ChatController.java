package com.devsenior.sillon.chat;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.chat.dto.ChatDTO;
import com.devsenior.sillon.chat.dto.ChatRequest;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Chat público del salón: el cliente final conversa con el asistente sin crear cuenta.
 */
@Tag(name = "0 Público")
@RestController
@RequestMapping("/api/publico/salones/{slug}/chat")
public class ChatController {

    private final ChatbotService chatbotService;

    public ChatController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    @PostMapping
    public ChatDTO chatear(@PathVariable String slug, @Valid @RequestBody ChatRequest request) {
        return chatbotService.responder(slug, request);
    }
}
