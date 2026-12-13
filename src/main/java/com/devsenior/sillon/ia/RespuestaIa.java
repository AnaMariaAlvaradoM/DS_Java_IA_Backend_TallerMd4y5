package com.devsenior.sillon.ia;

public record RespuestaIa(
        String texto,
        String proveedor,
        String modelo,
        int tokensEntrada,
        int tokensSalida,
        double costoEstimadoUsd,
        long milisegundos) {
}