package com.salonia.service.impl;

import com.salonia.config.StripeProperties;
import com.salonia.dto.response.CheckoutResponse;
import com.salonia.dto.response.WebhookResponse;
import com.salonia.entity.EventoStripe;
import com.salonia.entity.Plan;
import com.salonia.entity.Salon;
import com.salonia.entity.TipoCompra;
import com.salonia.exception.ConflictException;
import com.salonia.exception.EntityNotFoundException;
import com.salonia.repository.EventoStripeRepository;
import com.salonia.repository.SalonRepository;
import com.salonia.service.PagoService;
import com.salonia.service.StripeClientService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.Subscription;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PagoServiceImpl implements PagoService {

    private final SalonRepository salonRepository;
    private final EventoStripeRepository eventoStripeRepository;
    private final StripeClientService stripeClientService;
    private final StripeProperties stripeProperties;

    @Override
    public CheckoutResponse crearSuscripcion(Long salonId) {
        Salon salon = validarSalon(salonId);
        if (salon.getPlan() == Plan.PRO) {
            throw new ConflictException("El salón ya tiene el plan PRO activo");
        }
        return stripeClientService.crearSesionSuscripcion(salonId);
    }

    @Override
    public CheckoutResponse comprarCreditos(Long salonId) {
        validarSalon(salonId);
        return stripeClientService.crearSesionCreditos(salonId);
    }

    @Override
    public WebhookResponse procesarWebhook(String payload, String signature) {
        if (signature == null || signature.isBlank()) {
            throw new IllegalArgumentException("Stripe-Signature es obligatoria");
        }

        Event event;
        try {
            event = Webhook.constructEvent(payload, signature,
                    stripeProperties.getWebhookSecret());
        } catch (SignatureVerificationException ex) {
            throw new IllegalArgumentException("Firma de Stripe inválida", ex);
        }

        if (eventoStripeRepository.existsById(event.getId())) {
            return new WebhookResponse(true, false);
        }

        switch (event.getType()) {
            case "checkout.session.completed" -> procesarCheckoutCompletado(event);
            case "customer.subscription.deleted" -> procesarSuscripcionEliminada(event);
            default -> { }
        }

        eventoStripeRepository.save(new EventoStripe(
                event.getId(), event.getType(), LocalDateTime.now()));
        return new WebhookResponse(true, true);
    }

    private void procesarCheckoutCompletado(Event event) {
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        if (deserializer.getObject().isEmpty()) return;

        if (deserializer.getObject().get() instanceof Session session) {
            if (session.getMetadata() == null) return;

            String salonIdValor = session.getMetadata().get("salonId");
            String tipoCompra = session.getMetadata().get("tipoCompra");
            if (salonIdValor == null) return;

            Salon salon = salonRepository.findById(Long.valueOf(salonIdValor))
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Salon no encontrado con id: " + salonIdValor));

            if (TipoCompra.SUSCRIPCION_PRO.name().equals(tipoCompra)) {
                salon.setPlan(Plan.PRO);
                salon.setCreditosIa((salon.getCreditosIa() == null ? 0 : salon.getCreditosIa()) + 300);
                if (session.getSubscription() instanceof String subscriptionId) {
                    salon.setStripeSuscripcionId(subscriptionId);
                }
            } else if (TipoCompra.PAQUETE_CREDITOS.name().equals(tipoCompra)) {
                salon.setCreditosIa((salon.getCreditosIa() == null ? 0 : salon.getCreditosIa()) + 200);
            }

            salonRepository.save(salon);
        }
    }

    private void procesarSuscripcionEliminada(Event event) {
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        if (deserializer.getObject().isEmpty()) return;

        if (deserializer.getObject().get() instanceof Subscription subscription) {
            salonRepository.findAll().stream()
                    .filter(salon -> subscription.getId().equals(salon.getStripeSuscripcionId()))
                    .findFirst()
                    .ifPresent(salon -> {
                        salon.setPlan(Plan.GRATIS);
                        salon.setStripeSuscripcionId(null);
                        salonRepository.save(salon);
                    });
        }
    }

    private Salon validarSalon(Long salonId) {
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new EntityNotFoundException("Salon no encontrado con id: " + salonId));
    }
}
