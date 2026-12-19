package com.salonia.service.impl;

import com.salonia.config.StripeProperties;
import com.salonia.dto.response.CheckoutResponse;
import com.salonia.entity.TipoCompra;
import com.salonia.service.StripeClientService;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StripeClientServiceImpl implements StripeClientService {

    private final StripeProperties stripeProperties;

    @Override
    public CheckoutResponse crearSesionSuscripcion(Long salonId) {
        return crearSesion(salonId, TipoCompra.SUSCRIPCION_PRO,
                stripeProperties.getPricePro(), SessionCreateParams.Mode.SUBSCRIPTION);
    }

    @Override
    public CheckoutResponse crearSesionCreditos(Long salonId) {
        return crearSesion(salonId, TipoCompra.PAQUETE_CREDITOS,
                stripeProperties.getPriceCreditos(), SessionCreateParams.Mode.PAYMENT);
    }

    private CheckoutResponse crearSesion(Long salonId, TipoCompra tipo, String priceId,
                                         SessionCreateParams.Mode mode) {
        validarConfiguracion(priceId, "stripe.price-" +
                (tipo == TipoCompra.SUSCRIPCION_PRO ? "pro" : "creditos"));

        String baseUrl = stripeProperties.getUrlPublica();
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = stripeProperties.getApiUrl();
        }

        try {
            SessionCreateParams params = SessionCreateParams.builder()
                    .setMode(mode)
                    .setSuccessUrl(baseUrl + "/api/pagos/resultado?estado=exito")
                    .setCancelUrl(baseUrl + "/api/pagos/resultado?estado=cancelado")
                    .putMetadata("salonId", salonId.toString())
                    .putMetadata("tipoCompra", tipo.name())
                    .addLineItem(SessionCreateParams.LineItem.builder()
                            .setPrice(priceId)
                            .setQuantity(1L)
                            .build())
                    .build();

            Session session = Session.create(params);
            return new CheckoutResponse(tipo, session.getId(), session.getUrl());
        } catch (StripeException ex) {
            throw new IllegalStateException("No fue posible crear la sesión de Stripe: " + ex.getMessage(), ex);
        }
    }

    private void validarConfiguracion(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Configure " + propertyName + " antes de utilizar pagos Stripe");
        }
    }
}
