package com.devsenior.salon.pagos.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.pagos.service.WebhookService;
import com.stripe.exception.SignatureVerificationException;

import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/pagos")
@Tag(
        name = "7 Pagos",
        description = "Pagos del plan PRO y paquetes de créditos de IA"
)
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, Boolean>> recibir(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String firma) {

        try {
            boolean procesado =
                    webhookService.procesarConResultado(payload, firma);

            return ResponseEntity.ok(
                    Map.of("procesado", procesado));

        } catch (SignatureVerificationException exception) {
            return ResponseEntity.badRequest()
                    .body(Map.of("procesado", false));
        }
    }
}