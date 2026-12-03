package com.devsenior.sillon.pago.service;

import com.devsenior.sillon.compartido.excepcion.ErrorPasarelaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.pago.config.PropiedadesStripe;
import com.devsenior.sillon.pago.dto.RespuestaSesionPago;
import com.devsenior.sillon.pago.model.TipoCompra;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Servicio encargado de gestionar las sesiones de pago en Stripe Checkout.
 */
@Service
public class ServicioPago {

    private final StripeClient stripeClient;
    private final SalonRepository salonRepository;
    private final PropiedadesStripe propiedadesStripe;
    private final String urlPublica;

    public ServicioPago(
            StripeClient stripeClient,
            SalonRepository salonRepository,
            PropiedadesStripe propiedadesStripe,
            @Value("${sillon.api.url-publica}") String urlPublica
    ) {
        this.stripeClient = stripeClient;
        this.salonRepository = salonRepository;
        this.propiedadesStripe = propiedadesStripe;
        this.urlPublica = normalizarUrlBase(urlPublica);
    }

    /**
     * Crea una sesión de Stripe Checkout para suscripción PRO o paquete de créditos.
     */
    public RespuestaSesionPago crearSesionPago(Long salonId, String correoDueno, TipoCompra tipoCompra) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el salón."));

        if (tipoCompra == TipoCompra.SUSCRIPCION_PRO && salon.getPlan() == Plan.PRO) {
            throw new ReglaDeNegocioException("El salón ya cuenta con el plan PRO.");
        }

        SessionCreateParams parametros = construirParametrosSesion(salon, correoDueno, tipoCompra);

        try {
            Session sesion = stripeClient.checkout().sessions().create(parametros);
            return new RespuestaSesionPago(tipoCompra, sesion.getId(), sesion.getUrl());
        } catch (StripeException ex) {
            throw new ErrorPasarelaException("No fue posible crear la sesión de pago en Stripe.", ex);
        }
    }

    private SessionCreateParams construirParametrosSesion(Salon salon, String correoDueno, TipoCompra tipoCompra) {
        String precioId = resolverPrecioId(tipoCompra);
        SessionCreateParams.Mode modo = resolverModo(tipoCompra);

        String referenciaSalon = String.valueOf(salon.getId());
        Map<String, String> metadata = Map.of(
                "salonId", referenciaSalon,
                "tipoCompra", tipoCompra.name()
        );

        SessionCreateParams.Builder constructor = SessionCreateParams.builder()
                .setMode(modo)
                .setCustomerEmail(correoDueno)
                .setSuccessUrl(urlPublica + "/api/pagos/resultado?estado=exito")
                .setCancelUrl(urlPublica + "/api/pagos/resultado?estado=cancelado")
                .setClientReferenceId(referenciaSalon)
                .putAllMetadata(metadata)
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setPrice(precioId)
                        .setQuantity(1L)
                        .build());

        if (tipoCompra == TipoCompra.SUSCRIPCION_PRO) {
            constructor.setSubscriptionData(SessionCreateParams.SubscriptionData.builder()
                    .putAllMetadata(metadata)
                    .build());
        }

        return constructor.build();
    }

    private String resolverPrecioId(TipoCompra tipoCompra) {
        return switch (tipoCompra) {
            case SUSCRIPCION_PRO -> propiedadesStripe.precioProId();
            case PAQUETE_CREDITOS -> propiedadesStripe.precioPaqueteId();
        };
    }

    private SessionCreateParams.Mode resolverModo(TipoCompra tipoCompra) {
        return switch (tipoCompra) {
            case SUSCRIPCION_PRO -> SessionCreateParams.Mode.SUBSCRIPTION;
            case PAQUETE_CREDITOS -> SessionCreateParams.Mode.PAYMENT;
        };
    }

    private String normalizarUrlBase(String url) {
        if (url != null && url.endsWith("/")) {
            return url.substring(0, url.length() - 1);
        }
        return url;
    }
}
