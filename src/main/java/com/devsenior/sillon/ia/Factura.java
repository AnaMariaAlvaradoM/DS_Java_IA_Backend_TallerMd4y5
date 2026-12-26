package com.devsenior.sillon.ia;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Lo que gastó una respuesta de la IA. El costo es un estimado con los precios de la configuración. */
public record Factura(String proveedor, String modelo, int tokensEntrada, int tokensSalida,
        BigDecimal costoEstimadoUsd, long milisegundos) {

    private static final int DECIMALES = 6;

    static Factura de(String proveedor, IaPropiedades.Proveedor configuracion, int tokensEntrada, int tokensSalida,
            long milisegundos) {
        BigDecimal costo = configuracion.precioEntrada().multiply(BigDecimal.valueOf(tokensEntrada))
                .add(configuracion.precioSalida().multiply(BigDecimal.valueOf(tokensSalida)))
                .movePointLeft(6)
                .setScale(DECIMALES, RoundingMode.HALF_UP);
        return new Factura(proveedor, configuracion.modelo(), tokensEntrada, tokensSalida, costo, milisegundos);
    }
}
