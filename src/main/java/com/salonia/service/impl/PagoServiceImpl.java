package com.salonia.service.impl;

import com.salonia.dto.response.CheckoutResponse;
import com.salonia.entity.TipoCompra;
import com.salonia.exception.EntityNotFoundException;
import com.salonia.repository.SalonRepository;
import com.salonia.service.PagoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PagoServiceImpl implements PagoService {

    private final SalonRepository salonRepository;

    @Override
    public CheckoutResponse crearSuscripcion(Long salonId) {
        validarSalon(salonId);
        String sesionId = "mock_session_sub_" + UUID.randomUUID();
        return new CheckoutResponse(
                TipoCompra.SUSCRIPCION_PRO,
                sesionId,
                "https://checkout.stripe.test/mock/suscripcion/" + sesionId
        );
    }

    @Override
    public CheckoutResponse comprarCreditos(Long salonId) {
        validarSalon(salonId);
        String sesionId = "mock_session_creditos_" + UUID.randomUUID();
        return new CheckoutResponse(
                TipoCompra.PAQUETE_CREDITOS,
                sesionId,
                "https://checkout.stripe.test/mock/creditos/" + sesionId
        );
    }

    @Override
    public void procesarWebhook(String payload, String signature) {
        // TODO: Validar firma y procesar eventos reales de Stripe.
    }

    private void validarSalon(Long salonId) {
        salonRepository.findById(salonId)
                .orElseThrow(() -> new EntityNotFoundException("Salon no encontrado con id: " + salonId));
    }
}
