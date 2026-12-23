package com.devsenior.sillon.pago.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades tipadas para la integración con Stripe.
 */
@ConfigurationProperties(prefix = "sillon.stripe")
public record PropiedadesStripe(
        String urlApi,
        String claveSecreta,
        String webhookSecreto,
        String precioProId,
        String precioPaqueteId
) {
}
