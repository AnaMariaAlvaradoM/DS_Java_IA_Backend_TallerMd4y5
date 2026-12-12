package com.devsenior.sillon.pago;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.PasarelaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;

@Service
public class GestionPagos {

    private final StripeClient stripe;
    private final PropiedadesStripe propiedades;
    private final SalonRepositorio salones;
    private final String urlPublica;

    public GestionPagos(StripeClient stripe, PropiedadesStripe propiedades, SalonRepositorio salones,
                        @Value("${sillon.url-publica}") String urlPublica) {
        this.stripe = stripe;
        this.propiedades = propiedades;
        this.salones = salones;
        this.urlPublica = urlPublica;
    }

    public PagoRespuesta crearSesion(UsuarioPrincipal principal, TipoCompra tipo) {
        Salon salon = salones.findById(principal.getSalonId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        // Si ya es PRO, se responde 409 antes de llamar a Stripe
        if (tipo == TipoCompra.SUSCRIPCION_PRO && salon.getPlan() == Plan.PRO) {
            throw new ReglaNegocioException("El salón ya está en el plan PRO");
        }

        boolean suscripcion = tipo == TipoCompra.SUSCRIPCION_PRO;
        // El precio lo decide el backend, nunca el cliente
        String precio = suscripcion ? propiedades.getPrecioPro() : propiedades.getPrecioCreditos();
        String salonId = String.valueOf(salon.getId());

        SessionCreateParams.Builder parametros = SessionCreateParams.builder()
                .setMode(suscripcion ? SessionCreateParams.Mode.SUBSCRIPTION : SessionCreateParams.Mode.PAYMENT)
                .setCustomerEmail(principal.getUsername())
                .setSuccessUrl(urlPublica + "/api/pagos/resultado?estado=exito")
                .setCancelUrl(urlPublica + "/api/pagos/resultado?estado=cancelado")
                .setClientReferenceId(salonId)
                .putMetadata("salonId", salonId)
                .putMetadata("tipo", tipo.name())
                .addLineItem(SessionCreateParams.LineItem.builder().setPrice(precio).setQuantity(1L).build());

        if (suscripcion) {
            parametros.setSubscriptionData(SessionCreateParams.SubscriptionData.builder()
                    .putMetadata("salonId", salonId)
                    .putMetadata("tipo", tipo.name())
                    .build());
        }

        try {
            Session sesion = stripe.v1().checkout().sessions().create(parametros.build());
            if (sesion.getUrl() == null) {
                throw new PasarelaException("Stripe no devolvió la dirección de pago");
            }
            return new PagoRespuesta(tipo, sesion.getId(), sesion.getUrl());
        } catch (StripeException e) {
            throw new PasarelaException("No se pudo crear la sesión de pago en Stripe");
        }
    }
}