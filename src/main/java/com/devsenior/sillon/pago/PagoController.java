package com.devsenior.sillon.pago;

import com.devsenior.sillon.pago.dto.PagoResponse;
import com.devsenior.sillon.pago.dto.ResultadoPagoResponse;
import com.devsenior.sillon.pago.dto.WebhookResponse;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private final PagoService pagoService;
    private final WebhookService webhookService;

    public PagoController(
            PagoService pagoService,
            WebhookService webhookService) {

        this.pagoService = pagoService;
        this.webhookService = webhookService;
    }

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

    @GetMapping("/resultado")
    public ResponseEntity<ResultadoPagoResponse> obtenerResultado(
            @RequestParam String estado) {

        return ResponseEntity.ok(
                pagoService.obtenerResultado(estado)
        );
    }
}