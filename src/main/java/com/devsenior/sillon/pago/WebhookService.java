package com.devsenior.sillon.pago;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.ErrorPasarelaException;
import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.compartido.NoEncontradoException;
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

@Service
public class WebhookService {

    private static final String COMPRA_COMPLETADA = "checkout.session.completed";
    private static final String SUSCRIPCION_CANCELADA = "customer.subscription.deleted";

    private final EventoStripeRepository eventoStripeRepository;
    private final SalonRepository salonRepository;
    private final StripeProperties stripeProperties;
    private final int creditosPlanPro;
    private final int creditosPaquete;
    private final Clock reloj;

    public WebhookService(EventoStripeRepository eventoStripeRepository,
                          SalonRepository salonRepository,
                          StripeProperties stripeProperties,
                          @Value("${sillon.negocio.creditos-plan-pro}") int creditosPlanPro,
                          @Value("${sillon.negocio.creditos-paquete}") int creditosPaquete,
                          Clock reloj) {
        this.eventoStripeRepository = eventoStripeRepository;
        this.salonRepository = salonRepository;
        this.stripeProperties = stripeProperties;
        this.creditosPlanPro = creditosPlanPro;
        this.creditosPaquete = creditosPaquete;
        this.reloj = reloj;
    }

    @Transactional
    public WebhookResponse procesar(String cuerpo, String firma) {
        Event evento = verificarFirma(cuerpo, firma);
        String eventoId = evento.getId();
        if (eventoId == null || eventoId.isBlank()) {
            throw new FirmaInvalidaException("El evento de Stripe no tiene identificador");
        }
        if (eventoStripeRepository.existsByEventoId(eventoId)) {
            return new WebhookResponse(true, false);
        }

        boolean aplicado = aplicar(evento);
        String tipo = evento.getType() == null ? "desconocido" : evento.getType();
        eventoStripeRepository.save(new EventoStripe(eventoId, tipo, LocalDateTime.now(reloj)));
        return new WebhookResponse(true, aplicado);
    }

    private Event verificarFirma(String cuerpo, String firma) {
        if (firma == null || firma.isBlank()) {
            throw new FirmaInvalidaException("Falta la firma de Stripe");
        }
        try {
            return Webhook.constructEvent(cuerpo, firma, stripeProperties.secretoWebhook());
        } catch (SignatureVerificationException ex) {
            throw new FirmaInvalidaException("La firma de Stripe no es válida");
        }
    }

    private boolean aplicar(Event evento) {
        if (COMPRA_COMPLETADA.equals(evento.getType())) {
            return aplicarCompra(evento);
        }
        if (SUSCRIPCION_CANCELADA.equals(evento.getType())) {
            return cancelarSuscripcion(evento);
        }
        return false;
    }

    private boolean aplicarCompra(Event evento) {
        StripeObject objeto = objetoDelEvento(evento);
        if (!(objeto instanceof Session sesion) || !"paid".equals(sesion.getPaymentStatus())) {
            return false;
        }

        Map<String, String> metadata = sesion.getMetadata();
        if (metadata == null) {
            return false;
        }
        TipoCompra tipo = tipoCompra(metadata.get("tipo"));
        Long salonId = salonId(metadata.get("salonId"));
        if (tipo == null || salonId == null) {
            return false;
        }

        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));

        if (tipo == TipoCompra.SUSCRIPCION_PRO) {
            salon.setPlan(Plan.PRO);
            salon.setStripeSuscripcionId(sesion.getSubscription());
            salon.setCreditosIa(salon.getCreditosIa() + creditosPlanPro);
        } else {
            salon.setCreditosIa(salon.getCreditosIa() + creditosPaquete);
        }

        salonRepository.saveAndFlush(salon);
        return true;
    }

    private boolean cancelarSuscripcion(Event evento) {
        StripeObject objeto = objetoDelEvento(evento);
        if (!(objeto instanceof Subscription suscripcion) || suscripcion.getId() == null) {
            return false;
        }

        Optional<Salon> salonEncontrado = salonRepository.findByStripeSuscripcionId(suscripcion.getId());
        if (salonEncontrado.isEmpty()) {
            return false;
        }

        Salon salon = salonEncontrado.get();
        salon.setPlan(Plan.GRATIS);
        salon.setStripeSuscripcionId(null);
        salonRepository.saveAndFlush(salon);
        return true;
    }

    private StripeObject objetoDelEvento(Event evento) {
        EventDataObjectDeserializer deserializador = evento.getDataObjectDeserializer();
        Optional<StripeObject> objeto = deserializador.getObject();
        if (objeto.isPresent()) {
            return objeto.get();
        }
        try {
            return deserializador.deserializeUnsafe();
        } catch (EventDataObjectDeserializationException ex) {
            throw new ErrorPasarelaException("No se pudo leer el evento de Stripe");
        }
    }

    private TipoCompra tipoCompra(String tipo) {
        if (tipo == null) {
            return null;
        }
        try {
            return TipoCompra.valueOf(tipo);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private Long salonId(String salonId) {
        if (salonId == null) {
            return null;
        }
        try {
            return Long.valueOf(salonId);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
