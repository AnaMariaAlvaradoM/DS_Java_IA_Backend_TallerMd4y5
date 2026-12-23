package com.devsenior.salon.pagos.service;

import com.devsenior.salon.pagos.model.TipoCompra;
import com.devsenior.salon.salon.model.Salon;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.devsenior.salon.pagos.model.EstadoSuscripcion;
import com.devsenior.salon.pagos.repository.SuscripcionRepository;

@Service
public class StripeService {

    private final StripeClient stripeClient;
    private final SuscripcionRepository suscripcionRepository;

    @Value("${stripe.price-premium}")
    private String pricePremium;

    @Value("${stripe.price-creditos}")
    private String priceCreditos;

    @Value("${stripe.url-exito}")
    private String urlExito;

    @Value("${stripe.url-cancelado}")
    private String urlCancelado;

    public StripeService(
            StripeClient stripeClient,
            SuscripcionRepository suscripcionRepository) {

        this.stripeClient = stripeClient;
        this.suscripcionRepository = suscripcionRepository;
    }
    public String crearCheckout(
            Salon salon,
            TipoCompra tipoCompra)
            throws StripeException {

        if (tipoCompra == TipoCompra.SUSCRIPCION_PRO) {

            suscripcionRepository
                    .findBySalonId(salon.getId())
                    .filter(s -> s.getEstado() == EstadoSuscripcion.ACTIVA)
                    .ifPresent(s -> {
                        throw new IllegalStateException(
                                "El salón ya tiene una suscripción Premium activa");
                    });
        }

        String priceId =
                tipoCompra == TipoCompra.SUSCRIPCION_PRO
                        ? pricePremium
                        : priceCreditos;

        SessionCreateParams.Mode modo =
                tipoCompra == TipoCompra.SUSCRIPCION_PRO
                        ? SessionCreateParams.Mode.SUBSCRIPTION
                        : SessionCreateParams.Mode.PAYMENT;

        SessionCreateParams params =
                SessionCreateParams.builder()
                        .setMode(modo)
                        .setSuccessUrl(urlExito)
                        .setCancelUrl(urlCancelado)

                        .putMetadata(
                                "salonId",
                                salon.getId().toString())

                        .putMetadata(
                                "tipoCompra",
                                tipoCompra.name())

                        .addLineItem(
                                SessionCreateParams.LineItem.builder()
                                        .setPrice(priceId)
                                        .setQuantity(1L)
                                        .build())

                        .build();

        Session session =
                stripeClient
                        .v1()
                        .checkout()
                        .sessions()
                        .create(params);

        return session.getUrl();
    }
}