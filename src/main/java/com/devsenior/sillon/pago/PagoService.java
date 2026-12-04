package com.devsenior.sillon.pago;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.DatoInvalidoException;
import com.devsenior.sillon.compartido.PasarelaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.pago.dto.ResultadoPagoDTO;
import com.devsenior.sillon.pago.dto.SesionPagoDTO;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;

/**
 * Crea las sesiones de Checkout. El backend decide el precio: el cliente de la API solo pide "plan PRO" o
 * "paquete de créditos". Ninguna llamada a Stripe va dentro de una transacción de base de datos.
 */
@Service
public class PagoService {

    static final String METADATA_SALON = "salonId";
    static final String METADATA_TIPO = "tipo";
    private static final String RUTA_RESULTADO = "/api/pagos/resultado?estado=";

    private final StripeClient stripeClient;
    private final StripeProperties stripe;
    private final SalonRepository salonRepository;
    private final String urlPublica;

    public PagoService(StripeClient stripeClient, StripeProperties stripe, SalonRepository salonRepository,
                       @Value("${sillon.url-publica}") String urlPublica) {
        this.stripeClient = stripeClient;
        this.stripe = stripe;
        this.salonRepository = salonRepository;
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
    }

    public SesionPagoDTO crearSesion(UsuarioPrincipal dueno, TipoCompra tipo) {
        Salon salon = salonRepository.findById(dueno.getSalonId())
                .orElseThrow(() -> new RecursoNoEncontradoException("El salón no existe"));
        if (tipo == TipoCompra.SUSCRIPCION_PRO && salon.getPlan() == Plan.PRO) {
            throw new ReglaNegocioException("El salón ya tiene el plan PRO activo");
        }
        try {
            Session sesion = stripeClient.v1().checkout().sessions().create(parametros(dueno, salon, tipo));
            return new SesionPagoDTO(tipo, sesion.getId(), sesion.getUrl());
        } catch (StripeException ex) {
            throw new PasarelaException("Stripe no pudo crear la sesión de pago: " + ex.getMessage(), ex);
        }
    }

    public ResultadoPagoDTO resultado(String estado) {
        return switch (estado) {
            case "exito" -> new ResultadoPagoDTO(estado,
                    "Pago recibido. En unos segundos verá los cambios en su salón.");
            case "cancelado" -> new ResultadoPagoDTO(estado,
                    "El pago se canceló y no se hizo ningún cobro. Puede intentarlo de nuevo cuando quiera.");
            default -> throw new DatoInvalidoException("El estado debe ser exito o cancelado");
        };
    }

    private SessionCreateParams parametros(UsuarioPrincipal dueno, Salon salon, TipoCompra tipo) {
        boolean esSuscripcion = tipo == TipoCompra.SUSCRIPCION_PRO;
        String salonId = String.valueOf(salon.getId());
        SessionCreateParams.Builder builder = SessionCreateParams.builder()
                .setMode(esSuscripcion ? SessionCreateParams.Mode.SUBSCRIPTION : SessionCreateParams.Mode.PAYMENT)
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setPrice(esSuscripcion ? stripe.precioPro() : stripe.precioCreditos())
                        .setQuantity(1L)
                        .build())
                .setCustomerEmail(dueno.getEmail())
                .setSuccessUrl(urlPublica + RUTA_RESULTADO + "exito")
                .setCancelUrl(urlPublica + RUTA_RESULTADO + "cancelado")
                .setClientReferenceId(salonId)
                .putMetadata(METADATA_SALON, salonId)
                .putMetadata(METADATA_TIPO, tipo.name());
        if (esSuscripcion) {
            builder.setSubscriptionData(SessionCreateParams.SubscriptionData.builder()
                    .putMetadata(METADATA_SALON, salonId)
                    .putMetadata(METADATA_TIPO, tipo.name())
                    .build());
        }
        return builder.build();
    }
}
