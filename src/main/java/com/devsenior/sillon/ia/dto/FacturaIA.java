package com.devsenior.sillon.ia.dto;

import java.math.BigDecimal;

public record FacturaIA(
        String proveedor,
        String modelo,
        int tokensEntrada,
        int tokensSalida,
        BigDecimal costoEstimado,
        long milisegundos
) {
    public static FacturaIA de(RespuestaIA respuesta) {
        return new FacturaIA(
                respuesta.proveedor(),
                respuesta.modelo(),
                respuesta.tokensEntrada(),
                respuesta.tokensSalida(),
                respuesta.costoEstimado(),
                respuesta.milisegundos()
        );
    }
}
