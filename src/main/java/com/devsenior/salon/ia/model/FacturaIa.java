package com.devsenior.salon.ia.model;

public record FacturaIa(
        String proveedor,
        String modelo,
        Integer tokensEntrada,
        Integer tokensSalida,
        Double costoEstimadoUsd,
        Long milisegundos
) {
}