package com.devsenior.sillon.pago;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.devsenior.sillon.compartido.ErrorPasarelaException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.stripe.StripeClient;
import com.stripe.exception.ApiException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.service.CheckoutService;
import com.stripe.service.checkout.SessionService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PagoServiceTest {

    private static final String URL_PUBLICA = "http://localhost:8080";

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private StripeClient stripeClient;

    @Mock
    private CheckoutService checkoutService;

    @Mock
    private SessionService sessionService;

    private PagoService pagoService;

    @BeforeEach
    void setUp() {
        StripeProperties propiedades = new StripeProperties("sk_test", "whsec_test",
                "price_pro", "price_creditos", "http://localhost:12111");
        pagoService = new PagoService(salonRepository, stripeClient, propiedades, URL_PUBLICA);
        when(stripeClient.checkout()).thenReturn(checkoutService);
        when(checkoutService.sessions()).thenReturn(sessionService);
    }

    @Test
    void rechazaOtraSuscripcionSiElSalonYaEsProSinLlamarAStripe() {
        Salon salon = salon(Plan.PRO, 310);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pagoService.iniciar(TipoCompra.SUSCRIPCION_PRO, 1L, "dueno@test.com"));

        assertEquals(409, ex.getCodigo());
        verifyNoInteractions(stripeClient);
    }

    @Test
    void creaSesionDeSuscripcionConPrecioYMetadata() throws Exception {
        Salon salon = salon(Plan.GRATIS, 10);
        Session sesion = sesion("cs_test_pro", "https://checkout.stripe.com/pro");
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(sessionService.create(any(SessionCreateParams.class))).thenReturn(sesion);

        PagoSesionResponse respuesta = pagoService.iniciar(TipoCompra.SUSCRIPCION_PRO, 1L, "dueno@test.com");

        assertEquals(TipoCompra.SUSCRIPCION_PRO, respuesta.tipo());
        assertEquals("cs_test_pro", respuesta.sesionId());
        assertEquals("https://checkout.stripe.com/pro", respuesta.urlPago());

        SessionCreateParams parametros = capturarParametros();
        assertEquals(SessionCreateParams.Mode.SUBSCRIPTION, parametros.getMode());
        assertEquals("price_pro", parametros.getLineItems().get(0).getPrice());
        assertEquals(1L, parametros.getLineItems().get(0).getQuantity());
        assertEquals("dueno@test.com", parametros.getCustomerEmail());
        assertEquals("1", parametros.getClientReferenceId());
        assertEquals(URL_PUBLICA + "/api/pagos/resultado?estado=exito", parametros.getSuccessUrl());
        assertEquals(URL_PUBLICA + "/api/pagos/resultado?estado=cancelado", parametros.getCancelUrl());
        assertEquals("1", parametros.getMetadata().get("salonId"));
        assertEquals("SUSCRIPCION_PRO", parametros.getMetadata().get("tipo"));
        assertEquals("1", parametros.getSubscriptionData().getMetadata().get("salonId"));
        assertEquals("SUSCRIPCION_PRO", parametros.getSubscriptionData().getMetadata().get("tipo"));
    }

    @Test
    void creaSesionDePaqueteEnModoPagoSinDatosDeSuscripcion() throws Exception {
        Salon salon = salon(Plan.GRATIS, 10);
        Session sesion = sesion("cs_test_creditos", "https://checkout.stripe.com/creditos");
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(sessionService.create(any(SessionCreateParams.class))).thenReturn(sesion);

        PagoSesionResponse respuesta = pagoService.iniciar(TipoCompra.PAQUETE_CREDITOS, 1L, "dueno@test.com");

        assertEquals(TipoCompra.PAQUETE_CREDITOS, respuesta.tipo());
        SessionCreateParams parametros = capturarParametros();
        assertEquals(SessionCreateParams.Mode.PAYMENT, parametros.getMode());
        assertEquals("price_creditos", parametros.getLineItems().get(0).getPrice());
        assertEquals("PAQUETE_CREDITOS", parametros.getMetadata().get("tipo"));
        assertNull(parametros.getSubscriptionData());
    }

    @Test
    void responde502SiStripeFallaAlCrearLaSesion() throws Exception {
        Salon salon = salon(Plan.GRATIS, 10);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(sessionService.create(any(SessionCreateParams.class)))
                .thenThrow(new ApiException("falla", null, null, 500, null));

        ErrorPasarelaException ex = assertThrows(ErrorPasarelaException.class,
                () -> pagoService.iniciar(TipoCompra.PAQUETE_CREDITOS, 1L, "dueno@test.com"));

        assertEquals(502, ex.getCodigo());
    }

    private SessionCreateParams capturarParametros() throws Exception {
        ArgumentCaptor<SessionCreateParams> captor = ArgumentCaptor.forClass(SessionCreateParams.class);
        verify(sessionService).create(captor.capture());
        return captor.getValue();
    }

    private Salon salon(Plan plan, int creditos) {
        Salon salon = mock(Salon.class);
        when(salon.getId()).thenReturn(1L);
        when(salon.getPlan()).thenReturn(plan);
        when(salon.getCreditosIa()).thenReturn(creditos);
        return salon;
    }

    private Session sesion(String id, String url) {
        Session sesion = mock(Session.class);
        when(sesion.getId()).thenReturn(id);
        when(sesion.getUrl()).thenReturn(url);
        return sesion;
    }
}
