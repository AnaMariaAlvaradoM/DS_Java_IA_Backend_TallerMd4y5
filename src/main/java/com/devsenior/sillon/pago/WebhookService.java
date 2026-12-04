package com.devsenior.sillon.pago;

import com.devsenior.sillon.compartido.excepciones.FirmaInvalidaException;
import com.devsenior.sillon.compartido.excepciones.PasarelaException;
import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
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

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class WebhookService {

    private static final Logger log =
            LoggerFactory.getLogger(WebhookService.class);

    private final StripeProperties stripeProperties;
    private final EventoStripeRepository eventoStripeRepository;
    private final SalonRepository salonRepository;
    private final PagoMapper pagoMapper;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final int creditosPro;
    private final int creditosPaquete;

    public WebhookService(
            StripeProperties stripeProperties,
            EventoStripeRepository eventoStripeRepository,
            SalonRepository salonRepository,
            PagoMapper pagoMapper,
            EntityManager entityManager,
            PlatformTransactionManager transactionManager,
            Clock clock,
            @Value("${sillon.creditos-pro}") int creditosPro,
            @Value("${sillon.creditos-paquete}") int creditosPaquete) {

        this.stripeProperties = stripeProperties;
        this.eventoStripeRepository = eventoStripeRepository;
        this.salonRepository = salonRepository;
        this.pagoMapper = pagoMapper;
        this.entityManager = entityManager;
        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
        this.clock = clock;
        this.creditosPro = creditosPro;
        this.creditosPaquete = creditosPaquete;
    }

    public WebhookResponse procesarWebhook(
            String cuerpo,
            String firma) {

        Event evento = verificarFirma(cuerpo, firma);

        try {

            return transactionTemplate.execute(
                    estado -> procesarEvento(evento)
            );

        } catch (DataIntegrityViolationException |
                 PersistenceException e) {

            // La transacción anterior ya fue revertida.
            // Comprobar si otra petición procesó el evento.

            if (eventoStripeRepository.existsById(evento.getId())) {

                return pagoMapper.toWebhookResponse(false);
            }

            throw e;
        }
    }

    private Event verificarFirma(
            String cuerpo,
            String firma) {

        if (firma == null || firma.isBlank()) {

            throw new FirmaInvalidaException(
                    "La firma de Stripe es obligatoria"
            );
        }

        try {

            return Webhook.constructEvent(
                    cuerpo,
                    firma,
                    stripeProperties.getSecretoWebhook()
            );

        } catch (SignatureVerificationException |
                 IllegalArgumentException e) {

            throw new FirmaInvalidaException(
                    "La firma de Stripe no es válida"
            );
        }
    }

    private WebhookResponse procesarEvento(Event evento) {

        if (eventoStripeRepository.existsById(evento.getId())) {

            return pagoMapper.toWebhookResponse(false);
        }

        EventoStripe registro = new EventoStripe(
                evento.getId(),
                evento.getType(),
                LocalDateTime.now(clock)
        );

        // Forzar una inserción real.
        // La clave primaria impide duplicar el evento.

        entityManager.persist(registro);
        entityManager.flush();

        switch (evento.getType()) {

            case "checkout.session.completed" ->
                    procesarCompra(evento);

            case "customer.subscription.deleted" ->
                    procesarCancelacion(evento);

            default -> {
                // Evento sin efectos sobre el negocio.
            }
        }

        return pagoMapper.toWebhookResponse(true);
    }

    private void procesarCompra(Event evento) {

        StripeObject objeto = obtenerObjetoEvento(evento);

        if (!(objeto instanceof Session sesion)) {

            throw new PasarelaException(
                    "El evento no contiene una sesión de pago válida"
            );
        }

        if (!"paid".equals(sesion.getPaymentStatus())) {
            return;
        }

        Map<String, String> metadata = sesion.getMetadata();

        if (metadata == null
                || metadata.get("salonId") == null
                || metadata.get("tipo") == null) {

            throw new PasarelaException(
                    "La sesión no contiene la metadata requerida"
            );
        }

        Long salonId;
        TipoCompra tipo;

        try {

            salonId = Long.valueOf(metadata.get("salonId"));

            tipo = TipoCompra.valueOf(metadata.get("tipo"));

        } catch (IllegalArgumentException e) {

            throw new PasarelaException(
                    "La metadata de la sesión no es válida"
            );
        }

        Salon salon = salonRepository.findSalonById(salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón no encontrado"
                        )
                );

        switch (tipo) {

            case SUSCRIPCION_PRO -> {

                String suscripcionId = sesion.getSubscription();

                if (suscripcionId == null
                        || suscripcionId.isBlank()) {

                    throw new PasarelaException(
                            "La sesión no contiene una suscripción válida"
                    );
                }

                salon.setPlan(Plan.PRO);

                salon.setStripeSuscripcionId(suscripcionId);

                salon.setCreditosIa(
                        salon.getCreditosIa() + creditosPro
                );
            }

            case PAQUETE_CREDITOS -> {

                salon.setCreditosIa(
                        salon.getCreditosIa() + creditosPaquete
                );
            }
        }

        salonRepository.save(salon);
    }

    private void procesarCancelacion(Event evento) {

        StripeObject objeto = obtenerObjetoEvento(evento);

        if (!(objeto instanceof Subscription suscripcion)) {

            throw new PasarelaException(
                    "El evento no contiene una suscripción válida"
            );
        }

        if (suscripcion.getId() == null
                || suscripcion.getId().isBlank()) {

            throw new PasarelaException(
                    "El identificador de suscripción no es válido"
            );
        }

        Salon salon = salonRepository
                .findSalonByStripeSuscripcionId(
                        suscripcion.getId()
                )
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón asociado a la suscripción no encontrado"
                        )
                );

        salon.setPlan(Plan.GRATIS);

        salon.setStripeSuscripcionId(null);

        salonRepository.save(salon);
    }

    private StripeObject obtenerObjetoEvento(Event evento) {

        EventDataObjectDeserializer deserializador =
                evento.getDataObjectDeserializer();

        var objeto = deserializador.getObject();

        if (objeto.isPresent()) {
            return objeto.get();
        }

        try {

            log.warn(
                    "Deserialización alternativa de evento Stripe: {}",
                    evento.getId()
            );

            return deserializador.deserializeUnsafe();

        } catch (EventDataObjectDeserializationException e) {

            throw new PasarelaException(
                    "No fue posible deserializar el evento de Stripe"
            );
        }
    }
}