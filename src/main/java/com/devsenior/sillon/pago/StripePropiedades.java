package com.devsenior.sillon.pago;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuración de Stripe: las propiedades sillon.stripe.* de application.properties. */
@ConfigurationProperties("sillon.stripe")
public record StripePropiedades(String urlApi, String claveSecreta, String secretoWebhook, String precioPro,
        String precioCreditos) {

    private static final String SIN_CONFIGURAR = "sin-configurar";

    /** El valor de relleno es público en Git: aceptarlo como secreto permitiría firmar avisos falsos. */
    public boolean tieneSecretoWebhook() {
        return secretoWebhook != null && !secretoWebhook.isBlank() && !SIN_CONFIGURAR.equals(secretoWebhook);
    }

    /** Evita que un registro o un error muestre las llaves. */
    @Override
    public String toString() {
        return "StripePropiedades[urlApi=" + urlApi + "]";
    }
}
