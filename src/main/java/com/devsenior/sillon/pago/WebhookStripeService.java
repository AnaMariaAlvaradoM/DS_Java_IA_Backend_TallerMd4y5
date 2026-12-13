package com.devsenior.sillon.pago;

import com.devsenior.sillon.compartido.excepcion.SolicitudInvalidaException;
import com.devsenior.sillon.pago.dto.WebhookResponse;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.net.Webhook;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Procesamiento transaccional e idempotente de eventos webhook enviados por Stripe.
 */
@Service
public class WebhookStripeService {

    private static final Logger log = LoggerFactory.getLogger(WebhookStripeService.class);

    private final SalonRepository salonRepository;
    private final EventoStripeRepository eventoStripeRepository;
    private final PropiedadesStripe propiedades;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final int creditosPlanPro;
    private final int creditosPaquete;

    public WebhookStripeService(
            SalonRepository salonRepository,
            EventoStripeRepository eventoStripeRepository,
            PropiedadesStripe propiedades,
            ObjectMapper objectMapper,
            Clock clock,
            @Value("${sillon.negocio.creditos-plan-pro:300}") int creditosPlanPro,
            @Value("${sillon.negocio.creditos-paquete:200}") int creditosPaquete
    ) {
        this.salonRepository = salonRepository;
        this.eventoStripeRepository = eventoStripeRepository;
        this.propiedades = propiedades;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.creditosPlanPro = creditosPlanPro;
        this.creditosPaquete = creditosPaquete;
    }

    @Transactional
    public WebhookResponse procesarWebhook(String payloadCrudo, String firmaHeader) {
        if (payloadCrudo == null || payloadCrudo.isBlank() || firmaHeader == null || firmaHeader.isBlank()) {
            throw new SolicitudInvalidaException("Falta el cuerpo o la cabecera Stripe-Signature");
        }

        try {
            Webhook.Signature.verifyHeader(
                    payloadCrudo,
                    firmaHeader,
                    propiedades.getSecretoWebhook(),
                    Webhook.DEFAULT_TOLERANCE,
                    clock
            );
        } catch (SignatureVerificationException | RuntimeException ex) {
            throw new SolicitudInvalidaException("Firma o cuerpo del webhook de Stripe inválido");
        }

        JsonNode raiz;
        try {
            raiz = objectMapper.readTree(payloadCrudo);
        } catch (JacksonException ex) {
            throw new SolicitudInvalidaException("El cuerpo del webhook de Stripe no es un JSON válido");
        }

        String eventId = extraerTexto(raiz, "id");
        String eventType = extraerTexto(raiz, "type");
        if (eventId == null || eventType == null) {
            throw new SolicitudInvalidaException("El evento de Stripe no incluye id o type");
        }

        if (eventoStripeRepository.existsById(eventId)) {
            return new WebhookResponse(true, false);
        }

        JsonNode objeto = raiz.path("data").path("object");
        switch (eventType) {
            case "checkout.session.completed" -> procesarCheckoutCompletado(objeto);
            case "customer.subscription.deleted" -> procesarSuscripcionCancelada(objeto);
            default -> {
                // Otros eventos se registran como recibidos sin modificar salones
            }
        }

        EventoStripe registro = new EventoStripe(
                eventId,
                eventType,
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        );
        eventoStripeRepository.save(registro);
        return new WebhookResponse(true, true);
    }

    private void procesarCheckoutCompletado(JsonNode objeto) {
        if (objeto == null || !objeto.isObject()) {
            return;
        }
        String estadoPago = extraerTexto(objeto, "payment_status");
        if (!"paid".equalsIgnoreCase(estadoPago)) {
            return;
        }

        Long salonId = extraerSalonId(objeto);
        TipoCompra tipoCompra = extraerTipoCompra(objeto.path("metadata"));
        if (salonId == null || tipoCompra == null) {
            log.warn("Evento checkout.session.completed recibido sin salonId o tipo de compra válido");
            return;
        }

        salonRepository.findById(salonId).ifPresent(salon -> {
            String clienteId = extraerId(objeto, "customer");
            if (clienteId != null) {
                salon.setStripeClienteId(clienteId);
            }

            if (tipoCompra == TipoCompra.SUSCRIPCION_PRO) {
                salon.setPlan(Plan.PRO);
                String suscripcionId = extraerId(objeto, "subscription");
                if (suscripcionId != null) {
                    salon.setStripeSuscripcionId(suscripcionId);
                }
                salon.setCreditosIa(salon.getCreditosIa() + creditosPlanPro);
            } else if (tipoCompra == TipoCompra.PAQUETE_CREDITOS) {
                salon.setCreditosIa(salon.getCreditosIa() + creditosPaquete);
            }

            salonRepository.save(salon);
        });
    }

    private void procesarSuscripcionCancelada(JsonNode objeto) {
        if (objeto == null || !objeto.isObject()) {
            return;
        }
        localizarSalonParaCancelacion(objeto).ifPresent(salon -> {
            salon.setPlan(Plan.GRATIS);
            salon.setStripeSuscripcionId(null);
            salonRepository.save(salon);
        });
    }

    private Optional<Salon> localizarSalonParaCancelacion(JsonNode objeto) {
        String suscripcionId = extraerTexto(objeto, "id");
        if (suscripcionId != null) {
            Optional<Salon> porSuscripcion = salonRepository.findByStripeSuscripcionId(suscripcionId);
            if (porSuscripcion.isPresent()) {
                return porSuscripcion;
            }
        }

        String clienteId = extraerId(objeto, "customer");
        if (clienteId != null) {
            Optional<Salon> porCliente = salonRepository.findByStripeClienteId(clienteId);
            if (porCliente.isPresent()) {
                return porCliente;
            }
        }

        Long salonId = extraerSalonId(objeto);
        if (salonId != null) {
            return salonRepository.findById(salonId);
        }
        return Optional.empty();
    }

    private Long extraerSalonId(JsonNode objeto) {
        JsonNode metadata = objeto.path("metadata");
        Long desdeMetadata = parsearLong(metadata.path("salonId"));
        if (desdeMetadata != null) {
            return desdeMetadata;
        }
        return parsearLong(objeto.path("client_reference_id"));
    }

    private TipoCompra extraerTipoCompra(JsonNode metadata) {
        String valor = extraerTexto(metadata, "tipoCompra");
        if (valor == null) {
            valor = extraerTexto(metadata, "tipo");
        }
        if (valor == null) {
            return null;
        }
        String normalizado = valor.trim().toUpperCase();
        return switch (normalizado) {
            case "SUSCRIPCION_PRO", "PRO" -> TipoCompra.SUSCRIPCION_PRO;
            case "PAQUETE_CREDITOS", "CREDITOS" -> TipoCompra.PAQUETE_CREDITOS;
            default -> null;
        };
    }

    private String extraerId(JsonNode nodo, String campo) {
        if (nodo == null || nodo.isMissingNode() || nodo.isNull()) {
            return null;
        }
        JsonNode valor = nodo.path(campo);
        if (valor.isMissingNode() || valor.isNull()) {
            return null;
        }
        if (valor.isObject()) {
            return extraerTexto(valor, "id");
        }
        return extraerTexto(nodo, campo);
    }

    private String extraerTexto(JsonNode nodo, String campo) {
        if (nodo == null || nodo.isMissingNode() || nodo.isNull()) {
            return null;
        }
        JsonNode valor = nodo.path(campo);
        if (valor.isMissingNode() || valor.isNull()) {
            return null;
        }
        if (valor.isString() || valor.isNumber() || valor.isBoolean()) {
            String texto = valor.asString();
            return texto != null && !texto.isBlank() ? texto.trim() : null;
        }
        return null;
    }

    private Long parsearLong(JsonNode valor) {
        if (valor == null || valor.isMissingNode() || valor.isNull()) {
            return null;
        }
        if (valor.isNumber()) {
            return valor.asLong();
        }
        if (valor.isString()) {
            String texto = valor.asString().trim();
            if (texto.isEmpty()) {
                return null;
            }
            try {
                return Long.parseLong(texto);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }
}
