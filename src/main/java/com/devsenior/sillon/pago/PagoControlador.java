package com.devsenior.sillon.pago;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.ConfiguracionSwagger;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/pagos")
@Tag(name = "7 Pagos")
public class PagoControlador {

    private final PagoServicio pagoServicio;

    public PagoControlador(PagoServicio pagoServicio) {
        this.pagoServicio = pagoServicio;
    }

    @PostMapping("/suscripcion")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Crear sesión de Stripe Checkout para la suscripción al plan PRO (DUENO)")
    @SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
    public SesionPagoRespuesta crearSesionSuscripcion(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal) {
        return pagoServicio.crearSesionSuscripcion(principal.getSalonId(), principal.getUsername());
    }

    @PostMapping("/creditos")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Crear sesión de Stripe Checkout para el paquete de 200 créditos de IA (DUENO)")
    @SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
    public SesionPagoRespuesta crearSesionCreditos(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal) {
        return pagoServicio.crearSesionCreditos(principal.getSalonId(), principal.getUsername());
    }

    @PostMapping(value = "/webhook", consumes = {MediaType.TEXT_PLAIN_VALUE, MediaType.APPLICATION_JSON_VALUE, "*/*"})
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Recibir eventos firmados de Stripe (webhook idempotente, sin JWT)")
    public WebhookRespuesta webhook(
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String sigHeader) {
        return pagoServicio.procesarWebhook(payload, sigHeader);
    }

    @GetMapping("/resultado")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Página pública de retorno después del flujo de pago en Stripe")
    public ResultadoPagoRespuesta resultadoPago(@RequestParam(value = "estado", required = false) String estado) {
        return pagoServicio.obtenerResultado(estado);
    }
}
