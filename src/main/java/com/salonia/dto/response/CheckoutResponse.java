package com.salonia.dto.response;

import com.salonia.entity.TipoCompra;

public record CheckoutResponse(
        TipoCompra tipo,
        String sesionId,
        String urlPago
) {
}
