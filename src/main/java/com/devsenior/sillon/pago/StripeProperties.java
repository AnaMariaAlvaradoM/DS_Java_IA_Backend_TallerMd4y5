package com.devsenior.sillon.pago;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración tipada de Stripe (prefijo sillon.stripe). La dirección de la API es configurable para que el
 * calificador pueda usar su simulador sin llaves ni costo.
 */
@ConfigurationProperties(prefix = "sillon.stripe")
public record StripeProperties(
        String urlApi,
        String claveSecreta,
        String secretoWebhook,
        String precioPro,
        String precioCreditos
) {
}
