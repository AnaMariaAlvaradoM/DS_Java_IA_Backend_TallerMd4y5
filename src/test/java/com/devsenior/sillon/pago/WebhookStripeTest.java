package com.devsenior.sillon.pago;

import static com.devsenior.sillon.DatosDePrueba.NEGOCIO;
import static com.devsenior.sillon.DatosDePrueba.RELOJ;
import static com.devsenior.sillon.DatosDePrueba.SALON_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.DatosDePrueba;
import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.pago.dto.WebhookRespuesta;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.stripe.StripeClient;

/**
 * Webhook de Stripe con firmas reales calculadas en el test (HMAC-SHA256, como las firma Stripe).
 * Ningún test llama a Stripe: la verificación de la firma es local.
 */
@ExtendWith(MockitoExtension.class)
class WebhookStripeTest {

    private static final String SECRETO = "whsec_prueba";

    @Mock
    private EventoStripeRepository eventoRepository;
    @Mock
    private SalonRepository salonRepository;

    private WebhookService webhookService;
    private Salon salon;

    @BeforeEach
    void setUp() {
        StripeProperties propiedades = new StripeProperties("http://localhost:12111", "sk_test_x", SECRETO,
                "price_pro", "price_creditos");
        StripeClient stripeClient = new StripeConfig().stripeClient(propiedades);
        ProcesadorEventosStripe procesador = new ProcesadorEventosStripe(eventoRepository, salonRepository, NEGOCIO, RELOJ);
        webhookService = new WebhookService(stripeClient, propiedades, procesador);
        salon = DatosDePrueba.salon(Plan.GRATIS, 10);
    }

    @Test
    void pagoPro_activaElPlanGuardaLaSuscripcionYSuma300Creditos() {
        when(eventoRepository.existsById("evt_pro_1")).thenReturn(false);
        when(salonRepository.findById(SALON_ID)).thenReturn(Optional.of(salon));
        String cuerpo = checkout("evt_pro_1", "subscription", "\"sub_123\"", "SUSCRIPCION_PRO");

        WebhookRespuesta respuesta = webhookService.recibir(cuerpo, firmar(cuerpo, SECRETO));

        assertTrue(respuesta.procesado());
        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals("sub_123", salon.getStripeSuscripcionId());
        assertEquals(310, salon.getCreditosIa());
        verify(eventoRepository).save(any(EventoStripe.class));
    }

    @Test
    void paqueteDeCreditos_soloSuma200() {
        when(eventoRepository.existsById("evt_paquete_1")).thenReturn(false);
        when(salonRepository.findById(SALON_ID)).thenReturn(Optional.of(salon));
        String cuerpo = checkout("evt_paquete_1", "payment", "null", "PAQUETE_CREDITOS");

        webhookService.recibir(cuerpo, firmar(cuerpo, SECRETO));

        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(210, salon.getCreditosIa());
    }

    @Test
    void eventoRepetido_noSeAplicaDosVeces() {
        when(eventoRepository.existsById("evt_pro_1")).thenReturn(true);
        String cuerpo = checkout("evt_pro_1", "subscription", "\"sub_123\"", "SUSCRIPCION_PRO");

        WebhookRespuesta respuesta = webhookService.recibir(cuerpo, firmar(cuerpo, SECRETO));

        assertFalse(respuesta.procesado());
        assertEquals(10, salon.getCreditosIa());
        verify(salonRepository, never()).save(any());
        verify(eventoRepository, never()).save(any());
    }

    @Test
    void suscripcionCancelada_vuelveAGratisYConservaLosCreditos() {
        salon.setPlan(Plan.PRO);
        salon.setStripeSuscripcionId("sub_123");
        salon.setCreditosIa(510);
        when(eventoRepository.existsById("evt_cancela_1")).thenReturn(false);
        when(salonRepository.findByStripeSuscripcionId("sub_123")).thenReturn(Optional.of(salon));
        String cuerpo = "{\"id\":\"evt_cancela_1\",\"object\":\"event\",\"api_version\":\"2026-09-30.endive\","
                + "\"type\":\"customer.subscription.deleted\","
                + "\"data\":{\"object\":{\"id\":\"sub_123\",\"object\":\"subscription\",\"status\":\"canceled\"}}}";

        WebhookRespuesta respuesta = webhookService.recibir(cuerpo, firmar(cuerpo, SECRETO));

        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertNull(salon.getStripeSuscripcionId());
        assertEquals(510, salon.getCreditosIa());
    }

    @Test
    void firmaFalsa_responde400SinTocarNada() {
        String cuerpo = checkout("evt_pro_1", "subscription", "\"sub_123\"", "SUSCRIPCION_PRO");

        assertThrows(FirmaInvalidaException.class,
                () -> webhookService.recibir(cuerpo, firmar(cuerpo, "whsec_esta_no_es")));
        verify(eventoRepository, never()).existsById(any());
        verify(salonRepository, never()).save(any());
    }

    @Test
    void sinFirma_responde400() {
        assertThrows(FirmaInvalidaException.class,
                () -> webhookService.recibir("{\"id\":\"evt_falso\",\"type\":\"checkout.session.completed\"}", null));
    }

    @Test
    void tipoDeEventoQueSillonNoUsa_noSeProcesa() {
        when(eventoRepository.existsById("evt_otro_1")).thenReturn(false);
        String cuerpo = "{\"id\":\"evt_otro_1\",\"object\":\"event\",\"api_version\":\"2026-09-30.endive\","
                + "\"type\":\"invoice.paid\",\"data\":{\"object\":{\"id\":\"in_1\",\"object\":\"invoice\"}}}";

        WebhookRespuesta respuesta = webhookService.recibir(cuerpo, firmar(cuerpo, SECRETO));

        assertFalse(respuesta.procesado());
        verify(eventoRepository, never()).save(any());
    }

    private String checkout(String eventoId, String modo, String suscripcion, String tipo) {
        return "{\"id\":\"" + eventoId + "\",\"object\":\"event\",\"api_version\":\"2026-09-30.endive\","
                + "\"type\":\"checkout.session.completed\",\"data\":{\"object\":{\"id\":\"cs_test_1\","
                + "\"object\":\"checkout.session\",\"mode\":\"" + modo + "\",\"payment_status\":\"paid\","
                + "\"subscription\":" + suscripcion + ",\"metadata\":{\"salonId\":\"" + SALON_ID + "\",\"tipo\":\""
                + tipo + "\"}}}}";
    }

    private String firmar(String cuerpo, String secreto) {
        try {
            long tiempo = Instant.now().getEpochSecond();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] firma = mac.doFinal((tiempo + "." + cuerpo).getBytes(StandardCharsets.UTF_8));
            return "t=" + tiempo + ",v1=" + HexFormat.of().formatHex(firma);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
