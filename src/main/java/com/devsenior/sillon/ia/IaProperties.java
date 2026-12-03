package com.devsenior.sillon.ia;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.math.RoundingMode;

@ConfigurationProperties(prefix = "sillon.ia")
public record IaProperties(
        int timeoutSegundos,
        int maxTokens,
        Proveedor openai,
        Proveedor claude
) {
    public IaProperties {
        if (timeoutSegundos <= 0) {
            timeoutSegundos = 30;
        }
        if (maxTokens <= 0) {
            maxTokens = 1024;
        }
    }

    public record Proveedor(
            String url,
            String modelo,
            String llave,
            BigDecimal precioEntradaMillon,
            BigDecimal precioSalidaMillon
    ) {
        public BigDecimal calcularCosto(int tokensEntrada, int tokensSalida) {
            BigDecimal pe = precioEntradaMillon != null ? precioEntradaMillon : BigDecimal.ZERO;
            BigDecimal ps = precioSalidaMillon != null ? precioSalidaMillon : BigDecimal.ZERO;
            BigDecimal unMillon = BigDecimal.valueOf(1_000_000);
            BigDecimal costoEntrada = BigDecimal.valueOf(tokensEntrada).multiply(pe).divide(unMillon, 8, RoundingMode.HALF_UP);
            BigDecimal costoSalida = BigDecimal.valueOf(tokensSalida).multiply(ps).divide(unMillon, 8, RoundingMode.HALF_UP);
            return costoEntrada.add(costoSalida);
        }
    }
}
