package com.devsenior.sillon.pago;

import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.PasarelaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.pago.dto.SesionPagoResponse;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso para crear sesiones de pago en Stripe Checkout (plan PRO y paquetes de créditos).
 */
@Service
public class PagoService {

    private final SalonRepository salonRepository;
    private final StripeClient stripeClient;
    private final PropiedadesStripe propiedades;
    private final String urlPublica;

    public PagoService(
            SalonRepository salonRepository,
            StripeClient stripeClient,
            PropiedadesStripe propiedades,
            @Value("${sillon.url-publica:http://localhost:8080}") String urlPublica
    ) {
        this.salonRepository = salonRepository;
        this.stripeClient = stripeClient;
        this.propiedades = propiedades;
        this.urlPublica = urlPublica.replaceAll("/+$", "");
    }

    @Transactional(readOnly = true)
    public SesionPagoResponse crearSesionSuscripcion(UsuarioPrincipal principal) {
        Salon salon = buscarSalon(principal.getSalonId());
        if (salon.getPlan() == Plan.PRO) {
            throw new ConflictoException("El salón ya tiene el plan PRO activo");
        }
        return crearSesionCheckout(
                salon,
                principal,
                TipoCompra.SUSCRIPCION_PRO,
                SessionCreateParams.Mode.SUBSCRIPTION,
                propiedades.getPrecioPro()
        );
    }

    @Transactional(readOnly = true)
    public SesionPagoResponse crearSesionCreditos(UsuarioPrincipal principal) {
        Salon salon = buscarSalon(principal.getSalonId());
        return crearSesionCheckout(
                salon,
                principal,
                TipoCompra.PAQUETE_CREDITOS,
                SessionCreateParams.Mode.PAYMENT,
                propiedades.getPrecioCreditos()
        );
    }

    private SesionPagoResponse crearSesionCheckout(
            Salon salon,
            UsuarioPrincipal principal,
            TipoCompra tipoCompra,
            SessionCreateParams.Mode modo,
            String priceId
    ) {
        String salonIdTexto = salon.getId().toString();
        SessionCreateParams.Builder builder = SessionCreateParams.builder()
                .setMode(modo)
                .setCustomerEmail(principal.getEmail())
                .setClientReferenceId(salonIdTexto)
                .setSuccessUrl(urlPublica + "/api/pagos/resultado?estado=exito")
                .setCancelUrl(urlPublica + "/api/pagos/resultado?estado=cancelado")
                .putMetadata("salonId", salonIdTexto)
                .putMetadata("tipoCompra", tipoCompra.name())
                .addLineItem(
                        SessionCreateParams.LineItem.builder()
                                .setPrice(priceId)
                                .setQuantity(1L)
                                .build()
                );

        if (modo == SessionCreateParams.Mode.SUBSCRIPTION) {
            builder.setSubscriptionData(
                    SessionCreateParams.SubscriptionData.builder()
                            .putMetadata("salonId", salonIdTexto)
                            .putMetadata("tipoCompra", tipoCompra.name())
                            .build()
            );
        }

        try {
            Session session = stripeClient.v1().checkout().sessions().create(builder.build());
            return new SesionPagoResponse(tipoCompra, session.getId(), session.getUrl());
        } catch (StripeException ex) {
            throw new PasarelaException("No fue posible iniciar la sesión de pago en Stripe");
        }
    }

    private Salon buscarSalon(Long salonId) {
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
    }
}
