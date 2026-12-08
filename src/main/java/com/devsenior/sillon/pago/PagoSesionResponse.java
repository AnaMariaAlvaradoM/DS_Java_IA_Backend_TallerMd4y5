package com.devsenior.sillon.pago;

public record PagoSesionResponse(
        TipoCompra tipo,
        String sesionId,
        String urlPago
) {
}
