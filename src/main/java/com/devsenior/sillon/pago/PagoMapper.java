package com.devsenior.sillon.pago;

import com.devsenior.sillon.pago.dto.PagoResponse;
import com.devsenior.sillon.pago.dto.WebhookResponse;
import com.devsenior.sillon.pago.dto.ResultadoPagoResponse;
import com.stripe.model.checkout.Session;

import org.springframework.stereotype.Component;

@Component
public class PagoMapper {

    public PagoResponse toResponse(
            TipoCompra tipo,
            Session sesion) {

        return new PagoResponse(
                tipo,
                sesion.getId(),
                sesion.getUrl()
        );
    }

    public WebhookResponse toWebhookResponse(
            boolean procesado) {

        return new WebhookResponse(
                true,
                procesado
        );
    }

    public ResultadoPagoResponse toResultadoResponse(
            String mensaje) {

        return new ResultadoPagoResponse(mensaje);
    }
}