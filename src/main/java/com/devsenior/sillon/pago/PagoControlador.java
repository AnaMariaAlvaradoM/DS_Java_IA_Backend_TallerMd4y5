package com.devsenior.sillon.pago;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.ExcepcionNegocio;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

@RestController
@RequestMapping("/api/pagos")
public class PagoControlador {

    private final GestionPagos pagos;
    private final GestionWebhook webhook;

    public PagoControlador(GestionPagos pagos, GestionWebhook webhook) {
        this.pagos = pagos;
        this.webhook = webhook;
    }

    @PostMapping("/suscripcion")
    public PagoRespuesta suscripcion(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return pagos.crearSesion(principal, TipoCompra.SUSCRIPCION_PRO);
    }

    @PostMapping("/creditos")
    public PagoRespuesta creditos(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return pagos.crearSesion(principal, TipoCompra.PAQUETE_CREDITOS);
    }

    @PostMapping("/webhook")
    public WebhookRespuesta recibirWebhook(@RequestBody String cuerpo,
                                           @RequestHeader(value = "Stripe-Signature", required = false) String firma) {
        return webhook.procesar(cuerpo, firma);
    }

    @GetMapping("/resultado")
    public Map<String, String> resultado(@RequestParam String estado) {
        return switch (estado) {
            case "exito" -> Map.of("mensaje", "Pago recibido. Tu plan o tus créditos se actualizarán en unos segundos");
            case "cancelado" -> Map.of("mensaje", "El pago fue cancelado. No se te cobró nada");
            default -> throw new ExcepcionNegocio(HttpStatus.BAD_REQUEST, "El estado debe ser exito o cancelado");
        };
    }
}
