package com.devsenior.sillon.pago;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/pagos")
@Tag(name = "7 Pagos")
public class PagoController {

    private final PagoService pagoService;
    private final WebhookService webhookService;

    public PagoController(PagoService pagoService, WebhookService webhookService) {
        this.pagoService = pagoService;
        this.webhookService = webhookService;
    }

    @PostMapping("/suscripcion")
    @SecurityRequirement(name = "bearerAuth")
    public PagoSesionResponse suscripcion(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return pagoService.iniciar(TipoCompra.SUSCRIPCION_PRO, principal.getSalonId(), principal.getEmail());
    }

    @PostMapping("/creditos")
    @SecurityRequirement(name = "bearerAuth")
    public PagoSesionResponse creditos(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return pagoService.iniciar(TipoCompra.PAQUETE_CREDITOS, principal.getSalonId(), principal.getEmail());
    }

    @PostMapping("/webhook")
    public WebhookResponse webhook(@RequestBody String cuerpo,
                                   @RequestHeader(value = "Stripe-Signature", required = false) String firma) {
        return webhookService.procesar(cuerpo, firma);
    }

    @GetMapping("/resultado")
    public ResultadoPagoResponse resultado(@RequestParam(value = "estado", required = false) String estado) {
        if ("cancelado".equalsIgnoreCase(estado)) {
            return new ResultadoPagoResponse("Pago cancelado. No se realizó ningún cobro.");
        }
        if ("exito".equalsIgnoreCase(estado)) {
            return new ResultadoPagoResponse("Pago exitoso. El salón se actualizará cuando Stripe confirme la transacción.");
        }
        return new ResultadoPagoResponse("Consulta el estado de tu pago.");
    }
}
