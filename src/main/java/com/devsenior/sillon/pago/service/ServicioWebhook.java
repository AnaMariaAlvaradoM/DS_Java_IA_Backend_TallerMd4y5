package com.devsenior.sillon.pago.service;

import com.devsenior.sillon.compartido.excepcion.FirmaInvalidaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.pago.config.PropiedadesStripe;
import com.devsenior.sillon.pago.dto.RespuestaWebhook;
import com.devsenior.sillon.pago.model.EventoStripe;
import com.devsenior.sillon.pago.model.TipoCompra;
import com.devsenior.sillon.pago.repository.EventoStripeRepository;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.stripe.StripeClient;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.StripeObject;
import com.stripe.model.Subscription;
import com.stripe.model.checkout.Session;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Servicio encargado de validar, deduplicar y procesar eventos webhook de Stripe.
 */
@Service
public class ServicioWebhook {

    private final StripeClient stripeClient;
    private final PropiedadesStripe propiedadesStripe;
    private final EventoStripeRepository eventoStripeRepository;
    private final SalonRepository salonRepository;
    private final Clock reloj;
    private final int creditosPlanPro;
    private final int creditosPaquete;

    public ServicioWebhook(
            StripeClient stripeClient,
            PropiedadesStripe propiedadesStripe,
            EventoStripeRepository eventoStripeRepository,
            SalonRepository salonRepository,
            Clock reloj,
            @Value("${sillon.negocio.creditos-plan-pro}") int creditosPlanPro,
            @Value("${sillon.negocio.creditos-paquete}") int creditosPaquete
    ) {
        this.stripeClient = stripeClient;
        this.propiedadesStripe = propiedadesStripe;
        this.eventoStripeRepository = eventoStripeRepository;
        this.salonRepository = salonRepository;
        this.reloj = reloj;
        this.creditosPlanPro = creditosPlanPro;
        this.creditosPaquete = creditosPaquete;
    }

    /**
     * Verifica la firma de Stripe, valida idempotencia y aplica los cambios en una sola transacción.
     */
    @Transactional
    public RespuestaWebhook procesar(String payload, String firma) {
        Event evento = verificarYConstruirEvento(payload, firma);

        if (eventoStripeRepository.existsByStripeEventId(evento.getId())) {
            return new RespuestaWebhook(true, false);
        }

        switch (evento.getType()) {
            case "checkout.session.completed" -> procesarSesionCompletada(evento);
            case "customer.subscription.deleted" -> procesarSuscripcionEliminada(evento);
            default -> {
                // Otros eventos se registran sin efectos en el salón.
            }
        }

        guardarEvento(evento);
        return new RespuestaWebhook(true, true);
    }

    private Event verificarYConstruirEvento(String payload, String firma) {
        if (payload == null || payload.isBlank() || firma == null || firma.isBlank()) {
            throw new FirmaInvalidaException("Falta el cuerpo o la cabecera Stripe-Signature.");
        }

        try {
            return stripeClient.constructEvent(payload, firma, propiedadesStripe.webhookSecreto());
        } catch (SignatureVerificationException ex) {
            throw new FirmaInvalidaException("La firma de Stripe no es válida.");
        }
    }

    private void procesarSesionCompletada(Event evento) {
        Session sesion = deserializarObjeto(evento, Session.class);

        if (!"paid".equalsIgnoreCase(sesion.getPaymentStatus())) {
            return;
        }

        Map<String, String> metadata = sesion.getMetadata() != null ? sesion.getMetadata() : Map.of();
        Long salonId = resolverSalonId(sesion, metadata);
        TipoCompra tipoCompra = resolverTipoCompra(sesion, metadata);

        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el salón asociado al pago."));

        switch (tipoCompra) {
            case SUSCRIPCION_PRO -> {
                salon.setPlan(Plan.PRO);
                salon.setStripeSuscripcionId(sesion.getSubscription());
                salon.setCreditosIa(salon.getCreditosIa() + creditosPlanPro);
            }
            case PAQUETE_CREDITOS -> salon.setCreditosIa(salon.getCreditosIa() + creditosPaquete);
        }

        salonRepository.save(salon);
    }

    private void procesarSuscripcionEliminada(Event evento) {
        Subscription suscripcion = deserializarObjeto(evento, Subscription.class);
        salonRepository.findByStripeSuscripcionId(suscripcion.getId())
                .ifPresent(salon -> {
                    salon.setPlan(Plan.GRATIS);
                    salon.setStripeSuscripcionId(null);
                    salonRepository.save(salon);
                });
    }

    private <T extends StripeObject> T deserializarObjeto(Event evento, Class<T> tipoEsperado) {
        EventDataObjectDeserializer deserializador = evento.getDataObjectDeserializer();
        StripeObject objeto = deserializador.getObject().orElse(null);

        if (objeto == null) {
            try {
                objeto = deserializador.deserializeUnsafe();
            } catch (EventDataObjectDeserializationException ex) {
                throw new IllegalStateException("No se pudo deserializar el objeto del evento de Stripe.", ex);
            }
        }

        if (!tipoEsperado.isInstance(objeto)) {
            throw new IllegalStateException("El objeto del evento de Stripe no corresponde al tipo esperado: "
                    + tipoEsperado.getSimpleName());
        }

        return tipoEsperado.cast(objeto);
    }

    private Long resolverSalonId(Session sesion, Map<String, String> metadata) {
        String salonIdTexto = primerNoVacio(
                metadata.get("salonId"),
                metadata.get("salon_id"),
                sesion.getClientReferenceId()
        );
        return parsearSalonId(salonIdTexto);
    }

    private TipoCompra resolverTipoCompra(Session sesion, Map<String, String> metadata) {
        String tipoCompraTexto = primerNoVacio(
                metadata.get("tipoCompra"),
                metadata.get("tipo_compra"),
                metadata.get("tipo")
        );
        if (tipoCompraTexto != null) {
            return parsearTipoCompra(tipoCompraTexto);
        }
        if ("subscription".equalsIgnoreCase(sesion.getMode())) {
            return TipoCompra.SUSCRIPCION_PRO;
        }
        if ("payment".equalsIgnoreCase(sesion.getMode())) {
            return TipoCompra.PAQUETE_CREDITOS;
        }
        if (sesion.getSubscription() != null && !sesion.getSubscription().isBlank()) {
            return TipoCompra.SUSCRIPCION_PRO;
        }
        throw new IllegalStateException("Falta tipoCompra en la metadata de Stripe.");
    }

    private String primerNoVacio(String... valores) {
        for (String valor : valores) {
            if (valor != null && !valor.isBlank()) {
                return valor;
            }
        }
        return null;
    }

    private Long parsearSalonId(String salonIdTexto) {
        if (salonIdTexto == null || salonIdTexto.isBlank()) {
            throw new IllegalStateException("Falta salonId en la metadata de Stripe.");
        }
        try {
            return Long.valueOf(salonIdTexto);
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("El salonId en la metadata de Stripe no es válido.", ex);
        }
    }

    private TipoCompra parsearTipoCompra(String tipoCompraTexto) {
        if (tipoCompraTexto == null || tipoCompraTexto.isBlank()) {
            throw new IllegalStateException("Falta tipoCompra en la metadata de Stripe.");
        }
        try {
            return TipoCompra.valueOf(tipoCompraTexto);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("El tipoCompra en la metadata de Stripe no es válido.", ex);
        }
    }

    private void guardarEvento(Event evento) {
        EventoStripe registro = new EventoStripe();
        registro.setStripeEventId(evento.getId());
        registro.setTipo(evento.getType());
        registro.setFechaProcesado(LocalDateTime.now(reloj));
        eventoStripeRepository.save(registro);
    }
}
