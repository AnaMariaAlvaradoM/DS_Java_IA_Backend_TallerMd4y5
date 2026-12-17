package com.devsenior.sillon.ia;

public record Factura(
        String proveedor,
        String modelo,
        int tokensEntrada,
        int tokensSalida,
        double costoEstimadoUsd,
        long milisegundos) {

    public static Factura de(RespuestaIa r) {
        return new Factura(r.proveedor(), r.modelo(), r.tokensEntrada(), r.tokensSalida(), r.costoEstimadoUsd(),
                r.milisegundos());
    }
}
