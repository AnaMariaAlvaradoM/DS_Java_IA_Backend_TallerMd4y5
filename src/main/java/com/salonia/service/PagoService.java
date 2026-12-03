package com.salonia.service;

import com.salonia.dto.response.CheckoutResponse;

public interface PagoService {

    /** Crea una sesión simulada para la suscripción PRO. */
    CheckoutResponse crearSuscripcion(Long salonId);

    /** Crea una sesión simulada para la compra de créditos. */
    CheckoutResponse comprarCreditos(Long salonId);

    /** Procesa de forma simulada un evento webhook de Stripe. */
    void procesarWebhook(String payload, String signature);
}
