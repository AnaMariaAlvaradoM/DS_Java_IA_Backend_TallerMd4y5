package com.salonia.controller;

import com.salonia.dto.response.CheckoutResponse;
import com.salonia.dto.response.WebhookResponse;
import com.salonia.service.PagoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pagos")
@RequiredArgsConstructor
@Tag(name = "Pagos", description = "Checkout y webhooks de Stripe")
public class PagoController {

    private final PagoService pagoService;

    @Operation(summary = "Crear Checkout de suscripción PRO")
    @PostMapping("/suscripcion")
    public ResponseEntity<CheckoutResponse> crearSuscripcion(@RequestParam Long salonId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pagoService.crearSuscripcion(salonId));
    }

    @Operation(summary = "Crear Checkout real para comprar créditos IA")
    @PostMapping("/creditos")
    public ResponseEntity<CheckoutResponse> comprarCreditos(@RequestParam Long salonId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pagoService.comprarCreditos(salonId));
    }

    @Operation(summary = "Recibir evento firmado de Stripe")
    @PostMapping("/webhook")
    public ResponseEntity<?> webhook(@RequestBody String payload,
                                     @RequestHeader(value = "Stripe-Signature", required = false) String signature) {
        try {
            WebhookResponse response = pagoService.procesarWebhook(payload, signature);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }

    @Operation(summary = "Mostrar resultado de un pago")
    @GetMapping("/resultado")
    public ResponseEntity<String> resultado(@RequestParam String estado) {
        String mensaje = switch (estado.toLowerCase()) {
            case "exito" -> "Pago completado correctamente";
            case "cancelado" -> "Pago cancelado";
            default -> "Estado de pago desconocido";
        };
        return ResponseEntity.ok(mensaje);
    }
}
