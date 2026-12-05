package com.devsenior.sillon.pago.service;

import com.devsenior.sillon.compartido.excepcion.ErrorPasarelaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.pago.config.PropiedadesStripe;
import com.devsenior.sillon.pago.dto.RespuestaSesionPago;
import com.devsenior.sillon.pago.model.TipoCompra;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.service.CheckoutService;
import com.stripe.service.checkout.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioPagoTest {

    @Mock
    private StripeClient stripeClient;

    @Mock
    private CheckoutService checkoutService;

    @Mock
    private SessionService sessionService;

    @Mock
    private SalonRepository salonRepository;

    private PropiedadesStripe propiedadesStripe;
    private ServicioPago servicioPago;

    @BeforeEach
    void configurar() {
        propiedadesStripe = new PropiedadesStripe(
                "https://api.stripe.com",
                "sk_test_123",
                "whsec_123",
                "price_pro_test",
                "price_paquete_test"
        );
        servicioPago = new ServicioPago(
                stripeClient,
                salonRepository,
                propiedadesStripe,
                "https://sillon.app/"
        );
    }

    @Test
    void crearSesionSuscripcionProDebeConfigurarModoSuscripcionYMetadataEnSesionYSuscripcion() throws Exception {
        Salon salon = crearSalon(15L, Plan.GRATIS);
        Session sesionStripe = new Session();
        sesionStripe.setId("cs_test_pro");
        sesionStripe.setUrl("https://checkout.stripe.com/pay/cs_test_pro");

        when(salonRepository.findById(15L)).thenReturn(Optional.of(salon));
        when(stripeClient.checkout()).thenReturn(checkoutService);
        when(checkoutService.sessions()).thenReturn(sessionService);
        when(sessionService.create(any(SessionCreateParams.class))).thenReturn(sesionStripe);

        RespuestaSesionPago respuesta = servicioPago.crearSesionPago(
                15L,
                "dueno@salon.co",
                TipoCompra.SUSCRIPCION_PRO
        );

        assertEquals(TipoCompra.SUSCRIPCION_PRO, respuesta.tipo());
        assertEquals("cs_test_pro", respuesta.sesionId());
        assertEquals("https://checkout.stripe.com/pay/cs_test_pro", respuesta.urlPago());

        ArgumentCaptor<SessionCreateParams> captor = ArgumentCaptor.forClass(SessionCreateParams.class);
        verify(sessionService).create(captor.capture());

        SessionCreateParams params = captor.getValue();
        assertEquals(SessionCreateParams.Mode.SUBSCRIPTION, params.getMode());
        assertEquals("dueno@salon.co", params.getCustomerEmail());
        assertEquals("https://sillon.app/api/pagos/resultado?estado=exito", params.getSuccessUrl());
        assertEquals("https://sillon.app/api/pagos/resultado?estado=cancelado", params.getCancelUrl());
        assertEquals("15", params.getClientReferenceId());
        assertEquals("15", params.getMetadata().get("salonId"));
        assertEquals("SUSCRIPCION_PRO", params.getMetadata().get("tipoCompra"));
        assertEquals(1, params.getLineItems().size());
        assertEquals("price_pro_test", params.getLineItems().get(0).getPrice());
        assertEquals(1L, params.getLineItems().get(0).getQuantity());

        assertNotNull(params.getSubscriptionData());
        assertEquals("15", params.getSubscriptionData().getMetadata().get("salonId"));
        assertEquals("SUSCRIPCION_PRO", params.getSubscriptionData().getMetadata().get("tipoCompra"));
    }

    @Test
    void crearSesionPaqueteCreditosDebeConfigurarModoPagoSinSubscriptionData() throws Exception {
        Salon salon = crearSalon(20L, Plan.PRO);
        Session sesionStripe = new Session();
        sesionStripe.setId("cs_test_creditos");
        sesionStripe.setUrl("https://checkout.stripe.com/pay/cs_test_creditos");

        when(salonRepository.findById(20L)).thenReturn(Optional.of(salon));
        when(stripeClient.checkout()).thenReturn(checkoutService);
        when(checkoutService.sessions()).thenReturn(sessionService);
        when(sessionService.create(any(SessionCreateParams.class))).thenReturn(sesionStripe);

        RespuestaSesionPago respuesta = servicioPago.crearSesionPago(
                20L,
                "dueno@pro.co",
                TipoCompra.PAQUETE_CREDITOS
        );

        assertEquals(TipoCompra.PAQUETE_CREDITOS, respuesta.tipo());
        assertEquals("cs_test_creditos", respuesta.sesionId());
        assertEquals("https://checkout.stripe.com/pay/cs_test_creditos", respuesta.urlPago());

        ArgumentCaptor<SessionCreateParams> captor = ArgumentCaptor.forClass(SessionCreateParams.class);
        verify(sessionService).create(captor.capture());

        SessionCreateParams params = captor.getValue();
        assertEquals(SessionCreateParams.Mode.PAYMENT, params.getMode());
        assertEquals("price_paquete_test", params.getLineItems().get(0).getPrice());
        assertEquals("20", params.getClientReferenceId());
        assertEquals("20", params.getMetadata().get("salonId"));
        assertEquals("PAQUETE_CREDITOS", params.getMetadata().get("tipoCompra"));
        assertNull(params.getSubscriptionData());
    }

    @Test
    void solicitarSuscripcionCuandoSalonYaEsProDebeLanzar409SinLlamarAStripe() {
        Salon salon = crearSalon(30L, Plan.PRO);
        when(salonRepository.findById(30L)).thenReturn(Optional.of(salon));

        assertThrows(
                ReglaDeNegocioException.class,
                () -> servicioPago.crearSesionPago(30L, "dueno@pro.co", TipoCompra.SUSCRIPCION_PRO)
        );

        verifyNoInteractions(stripeClient);
    }

    @Test
    void crearSesionCuandoSalonNoExisteDebeLanzar404SinLlamarAStripe() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> servicioPago.crearSesionPago(99L, "dueno@salon.co", TipoCompra.SUSCRIPCION_PRO)
        );

        verifyNoInteractions(stripeClient);
    }

    @Test
    void crearSesionCuandoStripeFallaDebeLanzarErrorPasarela502() throws Exception {
        Salon salon = crearSalon(15L, Plan.GRATIS);
        when(salonRepository.findById(15L)).thenReturn(Optional.of(salon));
        when(stripeClient.checkout()).thenReturn(checkoutService);
        when(checkoutService.sessions()).thenReturn(sessionService);
        when(sessionService.create(any(SessionCreateParams.class))).thenThrow(mock(StripeException.class));

        assertThrows(
                ErrorPasarelaException.class,
                () -> servicioPago.crearSesionPago(15L, "dueno@salon.co", TipoCompra.PAQUETE_CREDITOS)
        );
    }

    private Salon crearSalon(Long id, Plan plan) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setPlan(plan);
        return salon;
    }
}
