package com.devsenior.sillon.pago;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.PasarelaException;
import com.devsenior.sillon.pago.dto.SesionPagoResponse;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.Rol;
import com.stripe.StripeClient;
import com.stripe.exception.ApiConnectionException;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PagoServiceTest {

    @Mock
    private SalonRepository salonRepository;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private StripeClient stripeClient;

    private PropiedadesStripe propiedades;
    private PagoService pagoService;

    @BeforeEach
    void setUp() {
        propiedades = new PropiedadesStripe();
        propiedades.setUrlApi("http://localhost:4010");
        propiedades.setClaveSecreta("sk_test_123");
        propiedades.setSecretoWebhook("whsec_123");
        propiedades.setPrecioPro("price_pro_test");
        propiedades.setPrecioCreditos("price_creditos_test");

        pagoService = new PagoService(
                salonRepository,
                stripeClient,
                propiedades,
                "http://localhost:8080/"
        );
    }

    @Test
    void creaSesionSuscripcionProConMetadatosEnSesionYSuscripcion() throws StripeException {
        Salon salon = crearSalon(1L, Plan.GRATIS);
        UsuarioPrincipal principal = crearPrincipal(1L, "dueno@salon.co");

        Session sesionMock = new Session();
        sesionMock.setId("cs_test_pro");
        sesionMock.setUrl("https://checkout.stripe.com/pay/cs_test_pro");

        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(stripeClient.v1().checkout().sessions().create(any(SessionCreateParams.class))).thenReturn(sesionMock);

        SesionPagoResponse respuesta = pagoService.crearSesionSuscripcion(principal);

        ArgumentCaptor<SessionCreateParams> captor = ArgumentCaptor.forClass(SessionCreateParams.class);
        verify(stripeClient.v1().checkout().sessions()).create(captor.capture());
        SessionCreateParams params = captor.getValue();

        assertEquals(SessionCreateParams.Mode.SUBSCRIPTION, params.getMode());
        assertEquals("dueno@salon.co", params.getCustomerEmail());
        assertEquals("1", params.getClientReferenceId());
        assertEquals("http://localhost:8080/api/pagos/resultado?estado=exito", params.getSuccessUrl());
        assertEquals("http://localhost:8080/api/pagos/resultado?estado=cancelado", params.getCancelUrl());
        assertEquals("1", params.getMetadata().get("salonId"));
        assertEquals("SUSCRIPCION_PRO", params.getMetadata().get("tipoCompra"));
        assertEquals("1", params.getSubscriptionData().getMetadata().get("salonId"));
        assertEquals("SUSCRIPCION_PRO", params.getSubscriptionData().getMetadata().get("tipoCompra"));
        assertEquals("price_pro_test", params.getLineItems().get(0).getPrice());

        assertEquals(TipoCompra.SUSCRIPCION_PRO, respuesta.tipo());
        assertEquals("cs_test_pro", respuesta.sesionId());
        assertEquals("https://checkout.stripe.com/pay/cs_test_pro", respuesta.urlPago());
    }

    @Test
    void rechazaCon409SiElSalonYaEsProSinLlamarAStripe() throws StripeException {
        Salon salon = crearSalon(1L, Plan.PRO);
        UsuarioPrincipal principal = crearPrincipal(1L, "dueno@salon.co");
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        assertThrows(ConflictoException.class, () -> pagoService.crearSesionSuscripcion(principal));
        verify(stripeClient.v1().checkout().sessions(), never()).create(any(SessionCreateParams.class));
    }

    @Test
    void creaSesionPaqueteCreditosEnModoPagoUnico() throws StripeException {
        Salon salon = crearSalon(2L, Plan.PRO);
        UsuarioPrincipal principal = crearPrincipal(2L, "dueno@salon.co");

        Session sesionMock = new Session();
        sesionMock.setId("cs_test_cred");
        sesionMock.setUrl("https://checkout.stripe.com/pay/cs_test_cred");

        when(salonRepository.findById(2L)).thenReturn(Optional.of(salon));
        when(stripeClient.v1().checkout().sessions().create(any(SessionCreateParams.class))).thenReturn(sesionMock);

        SesionPagoResponse respuesta = pagoService.crearSesionCreditos(principal);

        ArgumentCaptor<SessionCreateParams> captor = ArgumentCaptor.forClass(SessionCreateParams.class);
        verify(stripeClient.v1().checkout().sessions()).create(captor.capture());
        SessionCreateParams params = captor.getValue();

        assertEquals(SessionCreateParams.Mode.PAYMENT, params.getMode());
        assertEquals("price_creditos_test", params.getLineItems().get(0).getPrice());
        assertEquals("2", params.getMetadata().get("salonId"));
        assertEquals("PAQUETE_CREDITOS", params.getMetadata().get("tipoCompra"));

        assertEquals(TipoCompra.PAQUETE_CREDITOS, respuesta.tipo());
        assertEquals("cs_test_cred", respuesta.sesionId());
        assertEquals("https://checkout.stripe.com/pay/cs_test_cred", respuesta.urlPago());
    }

    @Test
    void lanza502CuandoStripeFalla() throws StripeException {
        Salon salon = crearSalon(1L, Plan.GRATIS);
        UsuarioPrincipal principal = crearPrincipal(1L, "dueno@salon.co");
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(stripeClient.v1().checkout().sessions().create(any(SessionCreateParams.class)))
                .thenThrow(new ApiConnectionException("Error de conexión con Stripe"));

        assertThrows(PasarelaException.class, () -> pagoService.crearSesionCreditos(principal));
    }

    private Salon crearSalon(Long id, Plan plan) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setPlan(plan);
        return salon;
    }

    private UsuarioPrincipal crearPrincipal(Long salonId, String email) {
        return new UsuarioPrincipal(10L, salonId, email, "hash", Rol.DUENO, true);
    }
}
