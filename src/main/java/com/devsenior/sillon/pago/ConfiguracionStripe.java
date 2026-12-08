package com.devsenior.sillon.pago;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.stripe.StripeClient;

@Configuration
@EnableConfigurationProperties(StripeProperties.class)
public class ConfiguracionStripe {

    @Bean
    public StripeClient stripeClient(StripeProperties propiedades) {
        return StripeClient.builder()
                .setApiKey(propiedades.claveSecreta())
                .setApiBase(propiedades.urlApi())
                .build();
    }
}
