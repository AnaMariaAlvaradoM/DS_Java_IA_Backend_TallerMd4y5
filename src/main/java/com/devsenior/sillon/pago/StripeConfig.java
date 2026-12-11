package com.devsenior.sillon.pago;

import com.stripe.StripeClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(StripeProperties.class)
public class StripeConfig {


    // Crea un cliente para comunicarse con la API de Stripe utilizando las propiedades configuradas en StripeProperties.
    @Bean
    public StripeClient stripeClient(
            StripeProperties stripeProperties) {

        return StripeClient.builder()
                .setApiKey(stripeProperties.getClaveSecreta())
                .setApiBase(stripeProperties.getUrlApi())
                .build();
    }
}