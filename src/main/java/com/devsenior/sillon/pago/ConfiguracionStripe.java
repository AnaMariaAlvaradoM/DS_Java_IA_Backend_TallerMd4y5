package com.devsenior.sillon.pago;

import com.stripe.StripeClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración del cliente de Stripe apuntando a {@code STRIPE_URL_API}.
 */
@Configuration
@EnableConfigurationProperties(PropiedadesStripe.class)
public class ConfiguracionStripe {

    @Bean
    public StripeClient stripeClient(PropiedadesStripe propiedades) {
        return StripeClient.builder()
                .setApiKey(propiedades.getClaveSecreta())
                .setApiBase(propiedades.getUrlApi())
                .build();
    }
}
