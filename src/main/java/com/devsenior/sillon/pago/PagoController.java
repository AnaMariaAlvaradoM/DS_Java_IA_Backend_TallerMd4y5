package com.devsenior.sillon.pago;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.OpenApiConfig;
import com.devsenior.sillon.pago.dto.ResultadoPagoDTO;
import com.devsenior.sillon.pago.dto.SesionPagoDTO;
import com.devsenior.sillon.pago.dto.WebhookRespuesta;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "7 Pagos")
@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private final PagoService pagoService;
    private final WebhookService webhookService;

    public PagoController(PagoService pagoService, WebhookService webhookService) {
        this.pagoService = pagoService;
        this.webhookService = webhookService;
    }

    @PostMapping("/suscripcion")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    public SesionPagoDTO suscripcion(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return pagoService.crearSesion(usuario, TipoCompra.SUSCRIPCION_PRO);
    }

    @PostMapping("/creditos")
    @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
    public SesionPagoDTO creditos(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return pagoService.crearSesion(usuario, TipoCompra.PAQUETE_CREDITOS);
    }

    /**
     * El cuerpo llega como texto plano: la firma de Stripe se calcula sobre el texto exacto.
     */
    @PostMapping("/webhook")
    public WebhookRespuesta webhook(@RequestBody String cuerpo,
                                    @RequestHeader(value = "Stripe-Signature", required = false) String firma) {
        return webhookService.recibir(cuerpo, firma);
    }

    /**
     * Página a la que vuelve Stripe después del pago.
     */
    @GetMapping("/resultado")
    public ResultadoPagoDTO resultado(@RequestParam String estado) {
        return pagoService.resultado(estado);
    }
}
