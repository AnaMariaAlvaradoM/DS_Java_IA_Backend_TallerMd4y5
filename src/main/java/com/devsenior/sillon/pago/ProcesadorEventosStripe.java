package com.devsenior.sillon.pago;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.NegocioProperties;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.Subscription;
import com.stripe.model.checkout.Session;

/**
 * Aplica cada evento de Stripe una sola vez. Todo en una sola transacción: si algo falla no queda ni el cambio
 * ni el evento guardado, y Stripe lo reintenta.
 */
@Component
public class ProcesadorEventosStripe {

    static final String CHECKOUT_COMPLETADO = "checkout.session.completed";
    static final String SUSCRIPCION_CANCELADA = "customer.subscription.deleted";
    private static final String PAGADO = "paid";

    private final EventoStripeRepository eventoRepository;
    private final SalonRepository salonRepository;
    private final NegocioProperties negocio;
    private final Clock clock;

    public ProcesadorEventosStripe(EventoStripeRepository eventoRepository, SalonRepository salonRepository,
                                   NegocioProperties negocio, Clock clock) {
        this.eventoRepository = eventoRepository;
        this.salonRepository = salonRepository;
        this.negocio = negocio;
        this.clock = clock;
    }

    /**
     * Devuelve true si el evento se aplicó, o false si ya se había procesado o no es de un tipo que Sillón use.
     */
    @Transactional
    public boolean procesar(Event evento) {
        if (eventoRepository.existsById(evento.getId())) {
            return false;
        }
        switch (evento.getType()) {
            case CHECKOUT_COMPLETADO -> aplicarCompra((Session) leerObjeto(evento));
            case SUSCRIPCION_CANCELADA -> cancelarSuscripcion((Subscription) leerObjeto(evento));
            default -> {
                return false;
            }
        }
        eventoRepository.save(new EventoStripe(evento.getId(), evento.getType(), LocalDateTime.now(clock)));
        return true;
    }

    private void aplicarCompra(Session sesion) {
        if (!PAGADO.equals(sesion.getPaymentStatus())) {
            return;
        }
        Map<String, String> metadata = sesion.getMetadata();
        if (metadata == null || metadata.get(PagoService.METADATA_SALON) == null
                || metadata.get(PagoService.METADATA_TIPO) == null) {
            throw new FirmaInvalidaException("El evento de pago no trae la metadata del salón");
        }
        Salon salon = salonRepository.findById(Long.valueOf(metadata.get(PagoService.METADATA_SALON)))
                .orElseThrow(() -> new RecursoNoEncontradoException("El salón del pago no existe"));
        TipoCompra tipo = TipoCompra.valueOf(metadata.get(PagoService.METADATA_TIPO));
        if (tipo == TipoCompra.SUSCRIPCION_PRO) {
            salon.setPlan(Plan.PRO);
            salon.setStripeSuscripcionId(sesion.getSubscription());
            salon.setCreditosIa(salon.getCreditosIa() + negocio.creditosPro());
        } else {
            salon.setCreditosIa(salon.getCreditosIa() + negocio.creditosPaquete());
        }
        salonRepository.save(salon);
    }

    /**
     * Suscripción cancelada en Stripe: el salón vuelve a GRATIS y conserva sus créditos.
     */
    private void cancelarSuscripcion(Subscription suscripcion) {
        salonRepository.findByStripeSuscripcionId(suscripcion.getId()).ifPresent(salon -> {
            salon.setPlan(Plan.GRATIS);
            salon.setStripeSuscripcionId(null);
            salonRepository.save(salon);
        });
    }

    /**
     * Si la versión de la API del evento no coincide con la de la librería, getObject() viene vacío: en ese caso
     * se usa la deserialización sin verificación de versión que ofrece la misma librería.
     */
    private StripeObject leerObjeto(Event evento) {
        return evento.getDataObjectDeserializer().getObject().orElseGet(() -> {
            try {
                return evento.getDataObjectDeserializer().deserializeUnsafe();
            } catch (EventDataObjectDeserializationException ex) {
                throw new FirmaInvalidaException("No se pudo leer el objeto del evento de Stripe");
            }
        });
    }
}
