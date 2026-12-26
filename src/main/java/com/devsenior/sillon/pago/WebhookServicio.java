package com.devsenior.sillon.pago;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.salon.SalonRepository;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.StripeObject;
import com.stripe.model.Subscription;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;

/** Comprueba que el aviso venga de Stripe y decide qué hacer con él. */
@Service
public class WebhookServicio {

    private static final Logger log = LoggerFactory.getLogger(WebhookServicio.class);
    private static final String PAGADO = "paid";

    private final StripePropiedades propiedades;
    private final CompraServicio compraServicio;
    private final SalonRepository salonRepository;

    public WebhookServicio(StripePropiedades propiedades, CompraServicio compraServicio,
            SalonRepository salonRepository) {
        this.propiedades = propiedades;
        this.compraServicio = compraServicio;
        this.salonRepository = salonRepository;
    }

    public WebhookRespuesta recibir(String cuerpo, String firma) {
        Event evento = verificar(cuerpo, firma);
        boolean procesado = switch (evento.getType()) {
            case "checkout.session.completed" -> aplicarCompra(evento, (Session) leerObjeto(evento));
            case "customer.subscription.deleted" -> cancelar(evento, (Subscription) leerObjeto(evento));
            default -> false;
        };
        return new WebhookRespuesta(true, procesado);
    }

    private Event verificar(String cuerpo, String firma) {
        if (!propiedades.tieneSecretoWebhook()) {
            log.error("Falta configurar STRIPE_SECRETO_WEBHOOK: se rechazan todos los avisos de Stripe");
            throw new FirmaInvalidaException("La firma del aviso no es válida");
        }
        if (firma == null || firma.isBlank()) {
            throw new FirmaInvalidaException("Falta la firma del aviso");
        }
        try {
            return Webhook.constructEvent(cuerpo, firma, propiedades.secretoWebhook());
        } catch (SignatureVerificationException | RuntimeException ex) {
            // RuntimeException: la librería de Stripe la lanza si el cuerpo no es un JSON válido
            throw new FirmaInvalidaException("La firma del aviso no es válida");
        }
    }

    private boolean aplicarCompra(Event evento, Session sesion) {
        if (!PAGADO.equals(sesion.getPaymentStatus())) {
            return false;
        }
        Map<String, String> metadata = sesion.getMetadata() == null ? Map.of() : sesion.getMetadata();
        Long salonId;
        TipoCompra tipo;
        try {
            salonId = Long.valueOf(metadata.getOrDefault(PasarelaStripe.METADATA_SALON, ""));
            tipo = TipoCompra.valueOf(metadata.getOrDefault(PasarelaStripe.METADATA_TIPO, ""));
        } catch (IllegalArgumentException ex) {
            log.warn("El evento {} no corresponde a una compra de Sillón", evento.getId());
            return false;
        }
        return switch (tipo) {
            case SUSCRIPCION_PRO -> compraServicio.activarPlanPro(evento.getId(), evento.getType(), salonId,
                    sesion.getSubscription());
            case PAQUETE_CREDITOS -> compraServicio.sumarPaquete(evento.getId(), evento.getType(), salonId);
        };
    }

    private boolean cancelar(Event evento, Subscription suscripcion) {
        return salonRepository.findByStripeSuscripcionId(suscripcion.getId())
                .map(salon -> compraServicio.cancelarPlanPro(evento.getId(), evento.getType(), salon.getId(),
                        suscripcion.getId()))
                .orElse(false);
    }

    /** Si la versión de la API de la cuenta no coincide con la de la librería, se lee sin verificar la versión. */
    private static StripeObject leerObjeto(Event evento) {
        EventDataObjectDeserializer lector = evento.getDataObjectDeserializer();
        return lector.getObject().orElseGet(() -> {
            try {
                return lector.deserializeUnsafe();
            } catch (EventDataObjectDeserializationException ex) {
                throw new IllegalStateException("No se pudo leer el evento " + evento.getId(), ex);
            }
        });
    }
}
