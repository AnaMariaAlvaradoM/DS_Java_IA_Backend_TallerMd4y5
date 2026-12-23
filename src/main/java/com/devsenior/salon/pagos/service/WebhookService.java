package com.devsenior.salon.pagos.service;

import java.time.LocalDateTime;

import com.devsenior.salon.pagos.model.EstadoSuscripcion;
import com.devsenior.salon.pagos.model.EventoStripe;
import com.devsenior.salon.pagos.model.Suscripcion;
import com.devsenior.salon.pagos.model.TipoCompra;
import com.devsenior.salon.pagos.repository.EventoStripeRepository;
import com.devsenior.salon.pagos.repository.SuscripcionRepository;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.model.TipoPlan;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stripe.StripeClient;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebhookService {

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;


    private final StripeClient stripeClient;
    private final EventoStripeRepository eventoStripeRepository;
    private final SalonRepository salonRepository;
    private final SuscripcionRepository suscripcionRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public WebhookService(
            StripeClient stripeClient,
            EventoStripeRepository eventoStripeRepository,
            SalonRepository salonRepository,
            SuscripcionRepository suscripcionRepository) {

        this.stripeClient = stripeClient;
        this.eventoStripeRepository = eventoStripeRepository;
        this.salonRepository = salonRepository;
        this.suscripcionRepository = suscripcionRepository;
    }
    @Transactional
    public void procesar(
            String payload,
            String firma)
            throws SignatureVerificationException {

        procesarConResultado(payload, firma);
    }

    @Transactional
    public boolean procesarConResultado(
            String payload,
            String firma)
            throws SignatureVerificationException {

        Event event = stripeClient.constructEvent(
                payload,
                firma,
                webhookSecret);

        if (eventoStripeRepository.existsByStripeEventId(event.getId())) {
            return false;
        }

        JsonNode objetoStripe = obtenerDataObject(payload);

        if ("checkout.session.completed".equals(event.getType())) {
            procesarCheckoutCompletado(objetoStripe);
        }

        if ("customer.subscription.deleted".equals(event.getType())) {
            procesarSuscripcionCancelada(objetoStripe);
        }

        EventoStripe evento = new EventoStripe();
        evento.setStripeEventId(event.getId());
        evento.setTipo(event.getType());
        evento.setRecibidoEn(LocalDateTime.now());

        eventoStripeRepository.save(evento);

        return true;
    }
    private JsonNode obtenerDataObject(
            String payload) {

        try {
            JsonNode eventoJson =
                    objectMapper.readTree(payload);

            JsonNode data =
                    eventoJson.path("data");

            JsonNode objetoStripe =
                    data.path("object");

            if (objetoStripe.isMissingNode()
                    || objetoStripe.isNull()) {

                throw new IllegalStateException(
                        "El evento de Stripe no contiene data.object");
            }

            return objetoStripe;

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "No se pudo leer el evento de Stripe",
                    exception);
        }
    }

    private void procesarCheckoutCompletado(
            JsonNode objetoStripe) {

        String salonIdTexto =
                objetoStripe
                        .path("metadata")
                        .path("salonId")
                        .asText(null);

        JsonNode metadata = objetoStripe.path("metadata");

        String tipoCompraTexto = metadata.path("tipo").asText(null);

        if (tipoCompraTexto == null || tipoCompraTexto.isBlank()) {
            tipoCompraTexto = metadata.path("tipoCompra").asText(null);
        }
        if (salonIdTexto == null
                || tipoCompraTexto == null) {

            throw new IllegalStateException(
                    "El checkout no contiene salonId o tipoCompra");
        }

        Long salonId =
                Long.valueOf(salonIdTexto);

        TipoCompra tipoCompra =
                TipoCompra.valueOf(
                        tipoCompraTexto);

        Salon salon =
                salonRepository
                        .findById(salonId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Salón no encontrado: "
                                                + salonId));

        if (tipoCompra
                == TipoCompra.SUSCRIPCION_PRO) {

            String customerId =
                    textoONull(
                            objetoStripe.path("customer"));

            String subscriptionId =
                    textoONull(
                            objetoStripe.path("subscription"));

            activarSuscripcionPremium(
                    salon,
                    customerId,
                    subscriptionId);

            return;
        }

        if (tipoCompra
                == TipoCompra.PAQUETE_CREDITOS) {

            agregarCreditos(
                    salon,
                    200);
        }
    }

    private void activarSuscripcionPremium(
            Salon salon,
            String customerId,
            String subscriptionId) {

        if (subscriptionId == null) {

            throw new IllegalStateException(
                    "El checkout no contiene subscription");
        }

        Suscripcion suscripcion =
                suscripcionRepository
                        .findBySalonId(salon.getId())
                        .orElseGet(Suscripcion::new);

        suscripcion.setSalon(
                salon);

        suscripcion.setEstado(
                EstadoSuscripcion.ACTIVA);

        suscripcion.setStripeCustomerId(
                customerId);

        suscripcion.setStripeSubscriptionId(
                subscriptionId);

        suscripcion.setFechaInicio(
                LocalDateTime.now());

        suscripcionRepository.save(
                suscripcion);

        salon.setPlan(
                TipoPlan.PRO);

        agregarCreditos(
                salon,
                300);
    }

    private void agregarCreditos(
            Salon salon,
            int cantidad) {

        int creditosActuales =
                salon.getCreditosIa() == null
                        ? 0
                        : salon.getCreditosIa();

        salon.setCreditosIa(
                creditosActuales + cantidad);

        salonRepository.save(
                salon);
    }

    private void procesarSuscripcionCancelada(
            JsonNode objetoStripe) {

        String subscriptionId =
                textoONull(
                        objetoStripe.path("id"));

        if (subscriptionId == null) {

            throw new IllegalStateException(
                    "La suscripción de Stripe no contiene ID");
        }

        Suscripcion suscripcion =
                suscripcionRepository
                        .findByStripeSubscriptionId(
                                subscriptionId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Suscripción no encontrada: "
                                                + subscriptionId));

        Salon salon =
                suscripcion.getSalon();

        salon.setPlan(
                TipoPlan.GRATIS);

        salonRepository.save(
                salon);

        suscripcion.setEstado(
                EstadoSuscripcion.CANCELADA);

        suscripcionRepository.save(
                suscripcion);
    }

    private String textoONull(
            JsonNode nodo) {

        if (nodo == null
                || nodo.isMissingNode()
                || nodo.isNull()) {

            return null;
        }

        String valor =
                nodo.asText();

        return valor.isBlank()
                ? null
                : valor;
    }
}