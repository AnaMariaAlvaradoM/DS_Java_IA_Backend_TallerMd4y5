package com.salonia.service;

import com.salonia.dto.response.CheckoutResponse;
import com.salonia.dto.response.WebhookResponse;

public interface PagoService {

    CheckoutResponse crearSuscripcion(Long salonId);

    CheckoutResponse comprarCreditos(Long salonId);

    WebhookResponse procesarWebhook(String payload, String signature);
}
