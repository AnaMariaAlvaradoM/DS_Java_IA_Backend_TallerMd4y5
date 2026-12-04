package com.devsenior.sillon.ia.dto;

import java.math.BigDecimal;

/**
 * Resumen de consumo, latencia y costo estimado de una llamada al motor de IA.
 */
public record FacturaIa(
        String proveedor,
        String modelo,
        int tokensEntrada,
        int tokensSalida,
        BigDecimal costoEstimadoUsd,
        long milisegundos
) {
}
