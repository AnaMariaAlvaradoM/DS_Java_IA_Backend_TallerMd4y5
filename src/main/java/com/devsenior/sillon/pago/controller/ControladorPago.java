package com.devsenior.sillon.pago.controller;

import com.devsenior.sillon.compartido.configuracion.ConfiguracionOpenApi;
import com.devsenior.sillon.pago.dto.RespuestaSesionPago;
import com.devsenior.sillon.pago.dto.RespuestaWebhook;
import com.devsenior.sillon.pago.model.TipoCompra;
import com.devsenior.sillon.pago.service.ServicioPago;
import com.devsenior.sillon.pago.service.ServicioWebhook;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoints para iniciar sesiones de pago en Stripe Checkout y mostrar el resultado de retorno.
 */
@RestController
@RequestMapping("/api/pagos")
@Tag(name = "7 Pagos", description = "Suscripción PRO, compra de créditos y webhook de Stripe")
public class ControladorPago {

    private final ServicioPago servicioPago;
    private final ServicioWebhook servicioWebhook;

    public ControladorPago(ServicioPago servicioPago, ServicioWebhook servicioWebhook) {
        this.servicioPago = servicioPago;
        this.servicioWebhook = servicioWebhook;
    }

    @PostMapping("/suscripcion")
    @SecurityRequirement(name = ConfiguracionOpenApi.ESQUEMA_BEARER)
    public ResponseEntity<RespuestaSesionPago> iniciarSuscripcion(
            @AuthenticationPrincipal UsuarioPrincipal principal
    ) {
        return ResponseEntity.ok(servicioPago.crearSesionPago(
                principal.getSalonId(),
                principal.getEmail(),
                TipoCompra.SUSCRIPCION_PRO
        ));
    }

    @PostMapping("/creditos")
    @SecurityRequirement(name = ConfiguracionOpenApi.ESQUEMA_BEARER)
    public ResponseEntity<RespuestaSesionPago> comprarCreditos(
            @AuthenticationPrincipal UsuarioPrincipal principal
    ) {
        return ResponseEntity.ok(servicioPago.crearSesionPago(
                principal.getSalonId(),
                principal.getEmail(),
                TipoCompra.PAQUETE_CREDITOS
        ));
    }

    @PostMapping("/webhook")
    public ResponseEntity<RespuestaWebhook> recibirWebhook(
            @RequestBody(required = false) String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String firma
    ) {
        return ResponseEntity.ok(servicioWebhook.procesar(payload, firma));
    }

    @GetMapping("/resultado")
    public ResponseEntity<Map<String, String>> mostrarResultado(
            @RequestParam(required = false) String estado
    ) {
        String estadoNormalizado = estado != null ? estado : "desconocido";
        String mensaje = switch (estadoNormalizado) {
            case "exito" -> "Pago completado. El plan o los créditos se activarán en unos instantes.";
            case "cancelado" -> "El proceso de pago fue cancelado. Puedes intentarlo nuevamente cuando lo desees.";
            default -> "Estado de pago recibido.";
        };
        return ResponseEntity.ok(Map.of(
                "estado", estadoNormalizado,
                "mensaje", mensaje
        ));
    }
}
