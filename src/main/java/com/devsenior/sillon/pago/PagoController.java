package com.devsenior.sillon.pago;

import com.devsenior.sillon.pago.dto.ResultadoPagoResponse;
import com.devsenior.sillon.pago.dto.SesionPagoResponse;
import com.devsenior.sillon.pago.dto.WebhookResponse;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints para iniciar pagos en Stripe, recibir webhooks y mostrar el resultado de redirección.
 */
@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private final PagoService pagoService;
    private final WebhookStripeService webhookStripeService;

    public PagoController(PagoService pagoService, WebhookStripeService webhookStripeService) {
        this.pagoService = pagoService;
        this.webhookStripeService = webhookStripeService;
    }

    @PostMapping("/suscripcion")
    public ResponseEntity<SesionPagoResponse> crearSuscripcion(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(pagoService.crearSesionSuscripcion(principal));
    }

    @PostMapping("/creditos")
    public ResponseEntity<SesionPagoResponse> comprarCreditos(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(pagoService.crearSesionCreditos(principal));
    }

    @PostMapping("/webhook")
    public ResponseEntity<WebhookResponse> recibirWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String signature
    ) {
        return ResponseEntity.ok(webhookStripeService.procesarWebhook(payload, signature));
    }

    @GetMapping("/resultado")
    public ResponseEntity<ResultadoPagoResponse> resultadoPago(
            @RequestParam(defaultValue = "exito") String estado
    ) {
        String mensaje = "exito".equalsIgnoreCase(estado)
                ? "Pago procesado correctamente. Ya puedes cerrar esta pestaña y volver a Sillón."
                : "El pago fue cancelado. No se realizó ningún cobro.";
        return ResponseEntity.ok(new ResultadoPagoResponse(estado, mensaje));
    }
}
