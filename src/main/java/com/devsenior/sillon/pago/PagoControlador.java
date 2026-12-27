package com.devsenior.sillon.pago;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.SwaggerConfig;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;

@Tag(name = "7 Pagos")
@RestController
@RequestMapping("/api/pagos")
public class PagoControlador {

    private final PagoServicio pagoServicio;
    private final WebhookServicio webhookServicio;

    public PagoControlador(PagoServicio pagoServicio, WebhookServicio webhookServicio) {
        this.pagoServicio = pagoServicio;
        this.webhookServicio = webhookServicio;
    }

    @SecurityRequirement(name = SwaggerConfig.TOKEN)
    @PostMapping("/suscripcion")
    public SesionPagoRespuesta pagarSuscripcion(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return pagoServicio.pagarSuscripcion(usuario);
    }

    @SecurityRequirement(name = SwaggerConfig.TOKEN)
    @PostMapping("/creditos")
    public SesionPagoRespuesta pagarCreditos(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return pagoServicio.pagarCreditos(usuario);
    }

    /** El cuerpo se recibe como texto: la firma se calcula sobre el texto exacto que envió Stripe. */
    @PostMapping("/webhook")
    public WebhookRespuesta webhook(@RequestBody String cuerpo,
            @RequestHeader(name = "Stripe-Signature", required = false) String firma) {
        return webhookServicio.recibir(cuerpo, firma);
    }

    /** Solo informa. El plan y los créditos los activa el webhook, no esta página. */
    @GetMapping("/resultado")
    public ResultadoRespuesta resultado(
            @RequestParam("estado") @Pattern(regexp = "exito|cancelado") String estado) {
        return new ResultadoRespuesta("exito".equals(estado)
                ? "Pago recibido. Su salón se actualizará en unos segundos"
                : "El pago fue cancelado. No se hizo ningún cobro");
    }
}
