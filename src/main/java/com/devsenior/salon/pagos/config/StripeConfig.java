package com.devsenior.salon.pagos.config;

import com.stripe.StripeClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StripeConfig {

    @Value("${stripe.secret-key}")
    private String secretKey;

    @Value("${stripe.url-api:}")
    private String apiBase;

    @Bean
    public StripeClient stripeClient() {

        if (apiBase == null || apiBase.isBlank()) {
            return new StripeClient(secretKey.trim());
        }

        return StripeClient.builder()
                .setApiKey(secretKey.trim())
                .setApiBase(apiBase.trim())
                .build();
    }
}