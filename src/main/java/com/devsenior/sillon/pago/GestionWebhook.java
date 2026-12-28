package com.devsenior.sillon.pago;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.compartido.PasarelaException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.StripeObject;
import com.stripe.model.Subscription;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;

@Service
public class GestionWebhook {

    private final PropiedadesStripe propiedades;
    private final EventoStripeRepositorio eventos;
    private final SalonRepositorio salones;
    private final Clock reloj;
    private final int creditosPro;
    private final int creditosPaquete;

    public GestionWebhook(PropiedadesStripe propiedades, EventoStripeRepositorio eventos,
                          SalonRepositorio salones, Clock reloj,
                          @Value("${sillon.creditos-pro}") int creditosPro,
                          @Value("${sillon.creditos-paquete}") int creditosPaquete) {
        this.propiedades = propiedades;
        this.eventos = eventos;
        this.salones = salones;
        this.reloj = reloj;
        this.creditosPro = creditosPro;
        this.creditosPaquete = creditosPaquete;
    }

    /** Todo en una sola transacción: si algo falla, no queda ni el cambio ni el evento, y Stripe reintenta. */
    @Transactional
    public WebhookRespuesta procesar(String cuerpo, String firma) {
        if (firma == null || firma.isBlank()) {
            throw new FirmaInvalidaException("Falta la cabecera Stripe-Signature");
        }

        Event evento;
        try {
            evento = Webhook.constructEvent(cuerpo, firma, propiedades.getSecretoWebhook());
        } catch (SignatureVerificationException e) {
            throw new FirmaInvalidaException("La firma de Stripe no es válida");
        } catch (RuntimeException e) {
            throw new FirmaInvalidaException("El evento recibido no es válido");
        }

        // Idempotencia: un evento repetido se ignora
        if (eventos.existsById(evento.getId())) {
            return new WebhookRespuesta(true, false);
        }

        switch (evento.getType()) {
            case "checkout.session.completed" -> aplicarCompra(objeto(evento));
            case "customer.subscription.deleted" -> cancelarSuscripcion(objeto(evento));
            default -> {
                // otros eventos: se guardan y no hacen nada
            }
        }

        eventos.save(new EventoStripe(evento.getId(), evento.getType(), LocalDateTime.now(reloj)));
        return new WebhookRespuesta(true, true);
    }

    private void aplicarCompra(StripeObject objeto) {
        if (!(objeto instanceof Session sesion) || !"paid".equals(sesion.getPaymentStatus())) {
            return;
        }
        Map<String, String> metadata = sesion.getMetadata();
        String salonIdTexto = metadata != null ? metadata.get("salonId") : null;
        if (salonIdTexto == null) {
            salonIdTexto = sesion.getClientReferenceId();
        }
        String tipo = metadata != null ? metadata.get("tipo") : null;
        if (salonIdTexto == null || tipo == null) {
            return;
        }

        Optional<Salon> encontrado = salones.findById(Long.valueOf(salonIdTexto));
        if (encontrado.isEmpty()) {
            return;
        }
        Salon salon = encontrado.get();

        if (TipoCompra.SUSCRIPCION_PRO.name().equals(tipo)) {
            salon.setPlan(Plan.PRO);
            salon.setStripeSuscripcionId(sesion.getSubscription());
            salon.setCreditosIa(salon.getCreditosIa() + creditosPro);
        } else if (TipoCompra.PAQUETE_CREDITOS.name().equals(tipo)) {
            salon.setCreditosIa(salon.getCreditosIa() + creditosPaquete);
        }
        salones.save(salon);
    }

    private void cancelarSuscripcion(StripeObject objeto) {
        if (!(objeto instanceof Subscription suscripcion)) {
            return;
        }
        salones.findByStripeSuscripcionId(suscripcion.getId()).ifPresent(salon -> {
            salon.setPlan(Plan.GRATIS); // conserva sus créditos
            salon.setStripeSuscripcionId(null);
            salones.save(salon);
        });
    }

    /** Si la versión de la API no coincide con la de la librería, se usa la lectura sin verificación de versión. */
    private StripeObject objeto(Event evento) {
        EventDataObjectDeserializer lector = evento.getDataObjectDeserializer();
        Optional<StripeObject> seguro = lector.getObject();
        if (seguro.isPresent()) {
            return seguro.get();
        }
        try {
            return lector.deserializeUnsafe();
        } catch (EventDataObjectDeserializationException e) {
            throw new PasarelaException("No se pudo leer el objeto del evento de Stripe");
        }
    }
}
