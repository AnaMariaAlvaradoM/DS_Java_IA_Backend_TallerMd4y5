package com.devsenior.salon.pagos.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.pagos.dto.CheckoutResponse;
import com.devsenior.salon.pagos.model.TipoCompra;
import com.devsenior.salon.pagos.service.StripeService;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;
import com.stripe.exception.StripeException;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/pagos")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "7 Pagos",
        description = "Pagos del plan PRO y paquetes de créditos de IA"
)
public class PagoController {

    private final StripeService stripeService;
    private final UsuarioRepository usuarioRepository;

    public PagoController(
            StripeService stripeService,
            UsuarioRepository usuarioRepository) {

        this.stripeService = stripeService;
        this.usuarioRepository = usuarioRepository;
    }

    @PostMapping("/suscripcion")
    public CheckoutResponse suscripcion(
            @AuthenticationPrincipal
            UsuarioAutenticado actor)
            throws StripeException {

        Usuario usuario =
                obtenerDueno(actor);

        Salon salon =
                obtenerSalon(usuario);

        String url =
                stripeService.crearCheckout(
                        salon,
                        TipoCompra.SUSCRIPCION_PRO);

        return new CheckoutResponse(url);
    }

    @PostMapping("/creditos")
    public CheckoutResponse creditos(
            @AuthenticationPrincipal
            UsuarioAutenticado actor)
            throws StripeException {

        Usuario usuario =
                obtenerDueno(actor);

        Salon salon =
                obtenerSalon(usuario);

        String url =
                stripeService.crearCheckout(
                        salon,
                        TipoCompra.PAQUETE_CREDITOS);

        return new CheckoutResponse(url);
    }

    @GetMapping("/resultado")
    @SecurityRequirements
    public Map<String, String> resultado(
            @RequestParam
            String estado) {

        String mensaje =
                switch (estado.toLowerCase()) {

                    case "exito" ->
                            "El pago fue recibido. "
                                    + "La actualización se confirmará "
                                    + "mediante el webhook de Stripe.";

                    case "cancelado" ->
                            "El pago fue cancelado. "
                                    + "No se realizó ningún cambio.";

                    default ->
                            throw new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "El estado debe ser exito o cancelado");
                };

        return Map.of(
                "mensaje",
                mensaje);
    }

    private Usuario obtenerDueno(
            UsuarioAutenticado actor) {

        if (actor == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado");
        }

        if (actor.rol() != RolUsuario.DUENO) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el dueño puede realizar pagos");
        }

        return usuarioRepository
                .findById(actor.id())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario no encontrado"));
    }

    private Salon obtenerSalon(
            Usuario usuario) {

        if (usuario.getSalon() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Salón no encontrado");
        }

        return usuario.getSalon();
    }
}