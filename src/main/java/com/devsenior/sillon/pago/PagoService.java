package com.devsenior.sillon.pago;

import com.devsenior.sillon.compartido.excepciones.PasarelaException;
import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepciones.ReglaNegocioException;
import com.devsenior.sillon.pago.dto.PagoResponse;
import com.devsenior.sillon.pago.dto.ResultadoPagoResponse;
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

import java.util.Map;

@Service
public class PagoService {

    private final StripeClient stripeClient;
    private final StripeProperties stripeProperties;
    private final SalonRepository salonRepository;
    private final PagoMapper pagoMapper;
    private final String urlPublica;

    public PagoService(
            StripeClient stripeClient,
            StripeProperties stripeProperties,
            SalonRepository salonRepository,
            PagoMapper pagoMapper,
            @Value("${sillon.url-publica}") String urlPublica) {

        this.stripeClient = stripeClient;
        this.stripeProperties = stripeProperties;
        this.salonRepository = salonRepository;
        this.pagoMapper = pagoMapper;
        this.urlPublica = urlPublica;
    }

    public PagoResponse crearSesion(
            UsuarioPrincipal usuario,
            TipoCompra tipo) {

        Salon salon = salonRepository.findById(usuario.getSalonId())
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón no encontrado"
                        )
                );

        boolean esSuscripcion =
                tipo == TipoCompra.SUSCRIPCION_PRO;

        if (esSuscripcion && salon.getPlan() == Plan.PRO) {
            throw new ReglaNegocioException(
                    "El salón ya cuenta con el plan PRO"
            );
        }

        String precioId = esSuscripcion
                ? stripeProperties.getPrecioPro()
                : stripeProperties.getPrecioCreditos();

        SessionCreateParams.Mode modo = esSuscripcion
                ? SessionCreateParams.Mode.SUBSCRIPTION
                : SessionCreateParams.Mode.PAYMENT;

        Map<String, String> metadata = Map.of(
                "salonId", salon.getId().toString(),
                "tipo", tipo.name()
        );

        String urlResultado = urlPublica.replaceAll("/+$", "")
                + "/api/pagos/resultado";

        SessionCreateParams.Builder parametros =
                SessionCreateParams.builder()
                        .setMode(modo)
                        .setCustomerEmail(usuario.getEmail())
                        .setClientReferenceId(salon.getId().toString())
                        .setSuccessUrl(urlResultado + "?estado=exito")
                        .setCancelUrl(urlResultado + "?estado=cancelado")
                        .putAllMetadata(metadata)
                        .addLineItem(
                                SessionCreateParams.LineItem.builder()
                                        .setPrice(precioId)
                                        .setQuantity(1L)
                                        .build()
                        );

        if (esSuscripcion) {

            parametros.setSubscriptionData(
                    SessionCreateParams.SubscriptionData.builder()
                            .putAllMetadata(metadata)
                            .build()
            );
        }

        try {

            Session sesion = stripeClient.v1()
                    .checkout()
                    .sessions()
                    .create(parametros.build());

            return pagoMapper.toResponse(tipo, sesion);

        } catch (StripeException e) {

            throw new PasarelaException(
                    "No fue posible crear la sesión de pago"
            );
        }
    }

    public ResultadoPagoResponse obtenerResultado(String estado) {

        String mensaje = switch (estado) {

            case "exito" ->
                    "La sesión de pago ha finalizado. "
                            + "Los beneficios se aplicarán al confirmar el pago.";

            case "cancelado" ->
                    "El proceso de pago ha sido cancelado.";

            default ->
                    "Estado de pago no reconocido.";
        };

        return pagoMapper.toResultadoResponse(mensaje);
    }
}