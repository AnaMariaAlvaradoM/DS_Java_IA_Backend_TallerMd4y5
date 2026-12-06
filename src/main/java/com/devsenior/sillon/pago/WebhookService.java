package com.devsenior.sillon.pago;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.pago.dto.WebhookRespuesta;
import com.stripe.StripeClient;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;

/**
 * Recibe el webhook: primero verifica la firma (sin firma o con firma falsa: 400) y después entrega el evento
 * al procesador, que lo aplica una sola vez dentro de una transacción.
 */
@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final StripeClient stripeClient;
    private final StripeProperties stripe;
    private final ProcesadorEventosStripe procesador;

    public WebhookService(StripeClient stripeClient, StripeProperties stripe, ProcesadorEventosStripe procesador) {
        this.stripeClient = stripeClient;
        this.stripe = stripe;
        this.procesador = procesador;
    }

    public WebhookRespuesta recibir(String cuerpo, String firma) {
        Event evento = verificar(cuerpo, firma);
        boolean procesado = procesador.procesar(evento);
        log.info("Webhook de Stripe id={} tipo={} procesado={}", evento.getId(), evento.getType(), procesado);
        return new WebhookRespuesta(true, procesado);
    }

    private Event verificar(String cuerpo, String firma) {
        if (firma == null || firma.isBlank()) {
            throw new FirmaInvalidaException("Falta la cabecera Stripe-Signature");
        }
        try {
            return stripeClient.constructEvent(cuerpo, firma, stripe.secretoWebhook());
        } catch (SignatureVerificationException ex) {
            throw new FirmaInvalidaException("La firma del webhook no es válida");
        } catch (RuntimeException ex) {
            throw new FirmaInvalidaException("El cuerpo del webhook no es un evento de Stripe válido");
        }
    }
}
