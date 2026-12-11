package com.devsenior.sillon.pago;

import com.devsenior.sillon.pago.dto.PagoResponse;
import com.devsenior.sillon.pago.dto.ResultadoPagoResponse;
import com.devsenior.sillon.pago.dto.WebhookResponse;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pagos")
@Tag(name = "7 Pagos")
public class PagoController {

    private final PagoService pagoService;
    private final WebhookService webhookService;

    public PagoController(
            PagoService pagoService,
            WebhookService webhookService) {

        this.pagoService = pagoService;
        this.webhookService = webhookService;
    }

    @Operation(summary = "Crear suscripción PRO",
            description = "Crea una sesión de Stripe Checkout para el plan PRO. Requiere rol DUENO.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/suscripcion")
    public ResponseEntity<PagoResponse> crearSuscripcion(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return ResponseEntity.ok(
                pagoService.crearSesion(
                        usuario,
                        TipoCompra.SUSCRIPCION_PRO
                )
        );
    }

    @Operation(summary = "Comprar créditos",
            description = "Crea una sesión de Stripe Checkout para un paquete de créditos. Requiere rol DUENO.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/creditos")
    public ResponseEntity<PagoResponse> comprarCreditos(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return ResponseEntity.ok(
                pagoService.crearSesion(
                        usuario,
                        TipoCompra.PAQUETE_CREDITOS
                )
        );
    }

    @Operation(summary = "Recibir evento de Stripe",
            description = "Procesa eventos de Stripe previa validación de Stripe-Signature. No requiere JWT.")
    @PostMapping("/webhook")
    public ResponseEntity<WebhookResponse> recibirWebhook(

            @RequestBody String cuerpo,

            @RequestHeader(
                    value = "Stripe-Signature",
                    required = false
            ) String firma) {

        return ResponseEntity.ok(
                webhookService.procesarWebhook(
                        cuerpo,
                        firma
                )
        );
    }

    @Operation(summary = "Consultar resultado del pago",
            description = "Muestra el resultado informado por Checkout. No acredita pagos.")
    @GetMapping("/resultado")
    public ResponseEntity<ResultadoPagoResponse> obtenerResultado(
            @RequestParam String estado) {

        return ResponseEntity.ok(
                pagoService.obtenerResultado(estado)
        );
    }
}