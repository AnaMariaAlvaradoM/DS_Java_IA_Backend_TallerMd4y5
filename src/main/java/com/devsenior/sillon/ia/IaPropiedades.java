package com.devsenior.sillon.ia;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuración de la IA: las propiedades sillon.ia.* de application.properties. */
@ConfigurationProperties("sillon.ia")
public record IaPropiedades(Duration tiempoConexion, Duration tiempoRespuesta, Proveedor openai, Proveedor claude) {

    private static final String SIN_CONFIGURAR = "sin-configurar";

    /** Los precios son en dólares por cada millón de tokens. */
    public record Proveedor(String url, String llave, String modelo, BigDecimal precioEntrada,
            BigDecimal precioSalida) {

        boolean tieneLlave() {
            return llave != null && !llave.isBlank() && !SIN_CONFIGURAR.equals(llave);
        }

        /** Evita que un registro o un error muestre la llave. */
        @Override
        public String toString() {
            return "Proveedor[url=" + url + ", modelo=" + modelo + "]";
        }
    }
}
