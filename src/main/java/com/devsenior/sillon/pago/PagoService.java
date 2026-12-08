package com.devsenior.sillon.pago;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.ErrorPasarelaException;
import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;

@Service
public class PagoService {

    private final SalonRepository salonRepository;
    private final StripeClient stripeClient;
    private final StripeProperties stripeProperties;
    private final String urlPublica;

    public PagoService(SalonRepository salonRepository,
                       StripeClient stripeClient,
                       StripeProperties stripeProperties,
                       @Value("${sillon.url-publica}") String urlPublica) {
        this.salonRepository = salonRepository;
        this.stripeClient = stripeClient;
        this.stripeProperties = stripeProperties;
        this.urlPublica = urlPublica;
    }

    public PagoSesionResponse iniciar(TipoCompra tipo, Long salonId, String email) {
        Salon salon = salonPorId(salonId);
        if (tipo == TipoCompra.SUSCRIPCION_PRO && salon.getPlan() == Plan.PRO) {
            throw new ReglaNegocioException("El salón ya tiene el plan PRO");
        }

        String precio = tipo == TipoCompra.SUSCRIPCION_PRO
                ? stripeProperties.precioPro()
                : stripeProperties.precioCreditos();
        SessionCreateParams.Mode modo = tipo == TipoCompra.SUSCRIPCION_PRO
                ? SessionCreateParams.Mode.SUBSCRIPTION
                : SessionCreateParams.Mode.PAYMENT;

        return crearSesion(salon, email, tipo, precio, modo, tipo == TipoCompra.SUSCRIPCION_PRO);
    }

    private PagoSesionResponse crearSesion(Salon salon, String email, TipoCompra tipo,
                                           String precio, SessionCreateParams.Mode modo,
                                           boolean conSuscripcion) {
        String salonId = String.valueOf(salon.getId());
        String base = urlPublica.endsWith("/")
                ? urlPublica.substring(0, urlPublica.length() - 1)
                : urlPublica;

        SessionCreateParams.Builder parametros = SessionCreateParams.builder()
                .setMode(modo)
                .setCustomerEmail(email)
                .setClientReferenceId(salonId)
                .setSuccessUrl(base + "/api/pagos/resultado?estado=exito")
                .setCancelUrl(base + "/api/pagos/resultado?estado=cancelado")
                .putMetadata("salonId", salonId)
                .putMetadata("tipo", tipo.name())
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setPrice(precio)
                        .setQuantity(1L)
                        .build());

        if (conSuscripcion) {
            parametros.setSubscriptionData(SessionCreateParams.SubscriptionData.builder()
                    .putMetadata("salonId", salonId)
                    .putMetadata("tipo", tipo.name())
                    .build());
        }

        try {
            Session sesion = stripeClient.checkout().sessions().create(parametros.build());
            if (sesion.getUrl() == null || sesion.getUrl().isBlank()) {
                throw new ErrorPasarelaException("Stripe no devolvió la URL de pago");
            }
            return new PagoSesionResponse(tipo, sesion.getId(), sesion.getUrl());
        } catch (StripeException ex) {
            throw new ErrorPasarelaException("No se pudo crear la sesión de pago");
        }
    }

    private Salon salonPorId(Long salonId) {
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));
    }
}
