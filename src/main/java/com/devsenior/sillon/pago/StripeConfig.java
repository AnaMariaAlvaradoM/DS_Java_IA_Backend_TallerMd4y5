package com.devsenior.sillon.pago;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.stripe.StripeClient;

@Configuration
public class StripeConfig {

    /**
     * Cliente de Stripe construido con la clave secreta y con la dirección base leída de STRIPE_URL_API.
     */
    @Bean
    public StripeClient stripeClient(StripeProperties propiedades) {
        return StripeClient.builder()
                .setApiKey(propiedades.claveSecreta())
                .setApiBase(propiedades.urlApi())
                .build();
    }
}
