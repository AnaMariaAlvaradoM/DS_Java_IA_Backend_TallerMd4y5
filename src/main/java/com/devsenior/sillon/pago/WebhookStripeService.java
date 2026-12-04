package com.devsenior.sillon.pago;

import com.devsenior.sillon.compartido.excepcion.PasarelaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.SolicitudInvalidaException;
import com.devsenior.sillon.pago.dto.WebhookResponse;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.StripeObject;
import com.stripe.model.Subscription;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Procesamiento transaccional e idempotente de eventos webhook enviados por Stripe.
 */
@Service
public class WebhookStripeService {

    private final SalonRepository salonRepository;
    private final EventoStripeRepository eventoStripeRepository;
    private final PropiedadesStripe propiedades;
    private final Clock clock;
    private final int creditosPlanPro;
    private final int creditosPaquete;

    public WebhookStripeService(
            SalonRepository salonRepository,
            EventoStripeRepository eventoStripeRepository,
            PropiedadesStripe propiedades,
            Clock clock,
            @Value("${sillon.negocio.creditos-plan-pro:300}") int creditosPlanPro,
            @Value("${sillon.negocio.creditos-paquete:200}") int creditosPaquete
    ) {
        this.salonRepository = salonRepository;
        this.eventoStripeRepository = eventoStripeRepository;
        this.propiedades = propiedades;
        this.clock = clock;
        this.creditosPlanPro = creditosPlanPro;
        this.creditosPaquete = creditosPaquete;
    }

    @Transactional
    public WebhookResponse procesarWebhook(String payloadCrudo, String firmaHeader) {
        if (payloadCrudo == null || payloadCrudo.isBlank() || firmaHeader == null || firmaHeader.isBlank()) {
            throw new SolicitudInvalidaException("Falta el cuerpo o la cabecera Stripe-Signature");
        }

        Event event;
        try {
            event = Webhook.constructEvent(
                    payloadCrudo,
                    firmaHeader,
                    propiedades.getSecretoWebhook(),
                    Webhook.DEFAULT_TOLERANCE,
                    clock
            );
        } catch (SignatureVerificationException | RuntimeException ex) {
            throw new SolicitudInvalidaException("Firma o cuerpo del webhook de Stripe inválido");
        }

        if (eventoStripeRepository.existsById(event.getId())) {
            return new WebhookResponse(true, false);
        }

        switch (event.getType()) {
            case "checkout.session.completed" -> procesarCheckoutCompletado((Session) deserializarObjeto(event));
            case "customer.subscription.deleted" -> procesarSuscripcionCancelada((Subscription) deserializarObjeto(event));
            default -> {
                // Otros eventos se registran como recibidos sin modificar salones
            }
        }

        EventoStripe registro = new EventoStripe(
                event.getId(),
                event.getType(),
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        );
        eventoStripeRepository.save(registro);
        return new WebhookResponse(true, true);
    }

    private StripeObject deserializarObjeto(Event event) {
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        if (event.getApiVersion() != null && deserializer.getObject().isPresent()) {
            return deserializer.getObject().get();
        }
        try {
            return deserializer.deserializeUnsafe();
        } catch (EventDataObjectDeserializationException ex) {
            throw new PasarelaException("No se pudo deserializar el objeto del evento de Stripe");
        }
    }

    private void procesarCheckoutCompletado(Session session) {
        if (!"paid".equalsIgnoreCase(session.getPaymentStatus())) {
            return;
        }

        Map<String, String> metadata = session.getMetadata();
        if (metadata == null || !metadata.containsKey("salonId") || !metadata.containsKey("tipoCompra")) {
            throw new PasarelaException("La sesión de Stripe no incluye los metadatos requeridos");
        }

        Long salonId;
        TipoCompra tipoCompra;
        try {
            salonId = Long.valueOf(metadata.get("salonId"));
            tipoCompra = TipoCompra.valueOf(metadata.get("tipoCompra"));
        } catch (IllegalArgumentException ex) {
            throw new PasarelaException("Metadatos inválidos en el evento de Stripe");
        }

        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        if (tipoCompra == TipoCompra.SUSCRIPCION_PRO) {
            salon.setPlan(Plan.PRO);
            salon.setStripeSuscripcionId(session.getSubscription());
            salon.setCreditosIa(salon.getCreditosIa() + creditosPlanPro);
        } else if (tipoCompra == TipoCompra.PAQUETE_CREDITOS) {
            salon.setCreditosIa(salon.getCreditosIa() + creditosPaquete);
        }

        salonRepository.save(salon);
    }

    private void procesarSuscripcionCancelada(Subscription subscription) {
        salonRepository.findByStripeSuscripcionId(subscription.getId())
                .ifPresent(salon -> {
                    salon.setPlan(Plan.GRATIS);
                    salon.setStripeSuscripcionId(null);
                    salonRepository.save(salon);
                });
    }
}
