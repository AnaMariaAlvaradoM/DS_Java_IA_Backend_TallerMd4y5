package com.devsenior.salon.ia.model;

public record RespuestaIa(
        String contenido,
        FacturaIa factura
) {

    public RespuestaIa {

        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException(
                    "La respuesta de la IA no puede estar vacía");
        }

        if (factura == null) {
            throw new IllegalArgumentException(
                    "La respuesta de la IA debe incluir una factura");
        }
    }
}