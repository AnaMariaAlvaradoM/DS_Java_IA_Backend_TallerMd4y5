package com.salonia.service;

import com.salonia.dto.response.CheckoutResponse;

public interface StripeClientService {
    CheckoutResponse crearSesionSuscripcion(Long salonId);
    CheckoutResponse crearSesionCreditos(Long salonId);
}
