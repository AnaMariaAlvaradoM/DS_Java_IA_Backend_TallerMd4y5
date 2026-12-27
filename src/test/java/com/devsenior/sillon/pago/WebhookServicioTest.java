package com.devsenior.sillon.pago;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.salon.SalonRepository;

@ExtendWith(MockitoExtension.class)
class WebhookServicioTest {

    @Mock
    private CompraServicio compraServicio;

    @Mock
    private SalonRepository salonRepository;

    @Test
    void sinSecretoConfiguradoSeRechazaInclusoUnAvisoFirmadoConElValorDeRelleno() {
        StripePropiedades propiedades =
                new StripePropiedades("http://localhost", "clave", "sin-configurar", "pro", "creditos");
        WebhookServicio webhookServicio = new WebhookServicio(propiedades, compraServicio, salonRepository);
        String cuerpo = "{\"id\":\"evt_1\",\"object\":\"event\",\"type\":\"checkout.session.completed\"}";
        String firma = FirmaStripe.firmar(cuerpo, "sin-configurar");

        assertThatThrownBy(() -> webhookServicio.recibir(cuerpo, firma)).isInstanceOf(FirmaInvalidaException.class);
        verifyNoInteractions(compraServicio);
    }
}
