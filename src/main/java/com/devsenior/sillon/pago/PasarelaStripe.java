package com.devsenior.sillon.pago;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.devsenior.sillon.compartido.PasarelaException;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;

/** Única clase que llama a Stripe. El precio lo elige aquí el backend, según el tipo de compra. */
@Component
public class PasarelaStripe {

    static final String METADATA_SALON = "salonId";
    static final String METADATA_TIPO = "tipo";

    private static final Logger log = LoggerFactory.getLogger(PasarelaStripe.class);

    private final StripeClient stripeClient;
    private final StripePropiedades propiedades;
    private final String urlPublica;

    public PasarelaStripe(StripeClient stripeClient, StripePropiedades propiedades,
            @Value("${sillon.url-publica}") String urlPublica) {
        this.stripeClient = stripeClient;
        this.propiedades = propiedades;
        this.urlPublica = urlPublica;
    }

    /** Crea la página de pago de Stripe. Si Stripe falla, responde 502 sin mostrar el detalle. */
    public SesionPagoRespuesta crearSesion(TipoCompra tipo, Long salonId, String correo) {
        try {
            Session sesion = stripeClient.v1().checkout().sessions().create(parametros(tipo, salonId, correo));
            if (sesion.getUrl() == null) {
                throw new PasarelaException("Stripe no entregó el enlace de pago. Intente de nuevo");
            }
            return new SesionPagoRespuesta(tipo, sesion.getId(), sesion.getUrl());
        } catch (StripeException ex) {
            log.error("Stripe rechazó la sesión de pago: codigo={}, solicitud={}", ex.getCode(), ex.getRequestId());
            throw new PasarelaException("No se pudo crear el pago con Stripe. Intente de nuevo");
        }
    }

    private SessionCreateParams parametros(TipoCompra tipo, Long salonId, String correo) {
        Map<String, String> metadata = Map.of(METADATA_SALON, salonId.toString(), METADATA_TIPO, tipo.name());
        SessionCreateParams.Builder parametros = SessionCreateParams.builder()
                .setCustomerEmail(correo)
                .setClientReferenceId(salonId.toString())
                .setSuccessUrl(urlPublica + "/api/pagos/resultado?estado=exito")
                .setCancelUrl(urlPublica + "/api/pagos/resultado?estado=cancelado")
                .putAllMetadata(metadata);
        String precio = switch (tipo) {
            case SUSCRIPCION_PRO -> {
                parametros.setMode(SessionCreateParams.Mode.SUBSCRIPTION)
                        .setSubscriptionData(SessionCreateParams.SubscriptionData.builder()
                                .putAllMetadata(metadata)
                                .build());
                yield propiedades.precioPro();
            }
            case PAQUETE_CREDITOS -> {
                parametros.setMode(SessionCreateParams.Mode.PAYMENT);
                yield propiedades.precioCreditos();
            }
        };
        return parametros.addLineItem(SessionCreateParams.LineItem.builder()
                .setPrice(precio)
                .setQuantity(1L)
                .build()).build();
    }
}
