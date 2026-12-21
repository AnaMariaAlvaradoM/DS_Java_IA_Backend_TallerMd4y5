package com.devsenior.sillon.pago;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.compartido.excepcion.SolicitudInvalidaException;
import com.devsenior.sillon.pago.dto.WebhookResponse;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class WebhookStripeServiceTest {

    private static final String SECRETO_WEBHOOK = "whsec_prueba_sillon";
    private static final Clock RELOJ_FIJO = Clock.fixed(
            Instant.parse("2026-12-01T15:00:00Z"),
            ZoneId.of("America/Bogota")
    );

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private EventoStripeRepository eventoStripeRepository;

    private WebhookStripeService webhookStripeService;

    @BeforeEach
    void setUp() {
        PropiedadesStripe propiedades = new PropiedadesStripe();
        propiedades.setSecretoWebhook(SECRETO_WEBHOOK);

        webhookStripeService = new WebhookStripeService(
                salonRepository,
                eventoStripeRepository,
                propiedades,
                new ObjectMapper(),
                RELOJ_FIJO,
                300,
                200
        );
    }

    @Test
    void rechazaCon400CuandoFirmaFaltaOEsInvalida() {
        String payload = crearPayloadCheckout("evt_invalido", "paid", "1", "SUSCRIPCION_PRO", "sub_1");

        assertThrows(
                SolicitudInvalidaException.class,
                () -> webhookStripeService.procesarWebhook(payload, null)
        );
        assertThrows(
                SolicitudInvalidaException.class,
                () -> webhookStripeService.procesarWebhook(payload, "t=12345,v1=firma_falsa")
        );
        verify(eventoStripeRepository, never()).save(any());
        verify(salonRepository, never()).save(any());
    }

    @Test
    void pagoProActivaplanProGuardaSuscripcionYSumaTrescientosCreditos() {
        Salon salon = crearSalon(1L, Plan.GRATIS, 10, null);
        String payload = crearPayloadCheckout("evt_pro_1", "paid", "1", "SUSCRIPCION_PRO", "sub_pro_123");
        String firma = firmarPayload(payload);

        when(eventoStripeRepository.existsById("evt_pro_1")).thenReturn(false);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookResponse respuesta = webhookStripeService.procesarWebhook(payload, firma);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());
        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals("sub_pro_123", salon.getStripeSuscripcionId());
        assertEquals(310, salon.getCreditosIa());

        ArgumentCaptor<EventoStripe> captor = ArgumentCaptor.forClass(EventoStripe.class);
        verify(eventoStripeRepository).save(captor.capture());
        assertEquals("evt_pro_1", captor.getValue().getId());
        assertEquals("checkout.session.completed", captor.getValue().getTipo());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0, 0), captor.getValue().getFechaProcesado());
        verify(salonRepository).save(salon);
    }

    @Test
    void paqueteCreditosSoloSumaDoscientosCreditosSinCambiarPlan() {
        Salon salon = crearSalon(1L, Plan.GRATIS, 5, null);
        String payload = crearPayloadCheckout("evt_cred_1", "paid", "1", "PAQUETE_CREDITOS", null);
        String firma = firmarPayload(payload);

        when(eventoStripeRepository.existsById("evt_cred_1")).thenReturn(false);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookResponse respuesta = webhookStripeService.procesarWebhook(payload, firma);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(205, salon.getCreditosIa());
        verify(salonRepository).save(salon);
    }

    @Test
    void eventoRepetidoSeIgnoraYNoVuelveASumarCreditos() {
        String payload = crearPayloadCheckout("evt_repetido", "paid", "1", "PAQUETE_CREDITOS", null);
        String firma = firmarPayload(payload);

        when(eventoStripeRepository.existsById("evt_repetido")).thenReturn(true);

        WebhookResponse respuesta = webhookStripeService.procesarWebhook(payload, firma);

        assertTrue(respuesta.recibido());
        assertFalse(respuesta.procesado());
        verify(salonRepository, never()).findById(any());
        verify(salonRepository, never()).save(any());
        verify(eventoStripeRepository, never()).save(any());
    }

    @Test
    void cancelacionDeSuscripcionVuelveAGratisConservandoCreditos() {
        Salon salon = crearSalon(1L, Plan.PRO, 240, "sub_pro_123");
        String payload = """
                {
                  "id": "evt_sub_del_1",
                  "object": "event",
                  "type": "customer.subscription.deleted",
                  "data": {
                    "object": {
                      "id": "sub_pro_123",
                      "object": "subscription"
                    }
                  }
                }
                """;
        String firma = firmarPayload(payload);

        when(eventoStripeRepository.existsById("evt_sub_del_1")).thenReturn(false);
        when(salonRepository.findByStripeSuscripcionId("sub_pro_123")).thenReturn(Optional.of(salon));

        WebhookResponse respuesta = webhookStripeService.procesarWebhook(payload, firma);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertNull(salon.getStripeSuscripcionId());
        assertEquals(240, salon.getCreditosIa());
        verify(salonRepository).save(salon);
        verify(eventoStripeRepository).save(any(EventoStripe.class));
    }

    @Test
    void procesaJsonRealistaDeStripeConCamposExtraParaCheckoutYCancelacion() {
        Salon salon = crearSalon(1L, Plan.GRATIS, 10, null);
        String payloadCheckout = """
                {
                  "id": "evt_real_checkout_1",
                  "object": "event",
                  "api_version": "2024-06-20",
                  "created": 1733065200,
                  "livemode": false,
                  "pending_webhooks": 1,
                  "type": "checkout.session.completed",
                  "data": {
                    "object": {
                      "id": "cs_test_real_1",
                      "object": "checkout.session",
                      "amount_total": 1500,
                      "currency": "usd",
                      "customer": "cus_real_123",
                      "subscription": "sub_real_123",
                      "mode": "subscription",
                      "payment_status": "paid",
                      "status": "complete",
                      "metadata": {
                        "salonId": 1,
                        "tipo": "SUSCRIPCION_PRO"
                      }
                    }
                  }
                }
                """;
        String firmaCheckout = firmarPayload(payloadCheckout);

        when(eventoStripeRepository.existsById("evt_real_checkout_1")).thenReturn(false);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookResponse respCheckout = webhookStripeService.procesarWebhook(payloadCheckout, firmaCheckout);

        assertTrue(respCheckout.recibido());
        assertTrue(respCheckout.procesado());
        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals("cus_real_123", salon.getStripeClienteId());
        assertEquals("sub_real_123", salon.getStripeSuscripcionId());
        assertEquals(310, salon.getCreditosIa());

        String payloadCancelacion = """
                {
                  "id": "evt_real_cancel_1",
                  "object": "event",
                  "api_version": "2024-06-20",
                  "created": 1733065300,
                  "livemode": false,
                  "type": "customer.subscription.deleted",
                  "data": {
                    "object": {
                      "id": "sub_otra_ref",
                      "object": "subscription",
                      "customer": "cus_real_123",
                      "status": "canceled",
                      "cancel_at_period_end": false,
                      "metadata": {
                        "salonId": "1"
                      }
                    }
                  }
                }
                """;
        String firmaCancelacion = firmarPayload(payloadCancelacion);

        when(eventoStripeRepository.existsById("evt_real_cancel_1")).thenReturn(false);
        when(salonRepository.findByStripeSuscripcionId("sub_otra_ref")).thenReturn(Optional.empty());
        when(salonRepository.findByStripeClienteId("cus_real_123")).thenReturn(Optional.of(salon));

        WebhookResponse respCancelacion = webhookStripeService.procesarWebhook(payloadCancelacion, firmaCancelacion);

        assertTrue(respCancelacion.recibido());
        assertTrue(respCancelacion.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertNull(salon.getStripeSuscripcionId());
        assertEquals(310, salon.getCreditosIa());
    }

    @Test
    void devuelve200SinLanzar502CuandoFaltanMetadatosOpcionalesEnCheckout() {
        String payload = """
                {
                  "id": "evt_sin_meta_1",
                  "type": "checkout.session.completed",
                  "data": {
                    "object": {
                      "id": "cs_sin_meta",
                      "payment_status": "paid"
                    }
                  }
                }
                """;
        String firma = firmarPayload(payload);
        when(eventoStripeRepository.existsById("evt_sin_meta_1")).thenReturn(false);

        WebhookResponse respuesta = webhookStripeService.procesarWebhook(payload, firma);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());
        verify(salonRepository, never()).save(any());
        verify(eventoStripeRepository).save(any(EventoStripe.class));
    }

    private Salon crearSalon(Long id, Plan plan, int creditos, String suscripcionId) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setPlan(plan);
        salon.setCreditosIa(creditos);
        salon.setStripeSuscripcionId(suscripcionId);
        return salon;
    }

    private String crearPayloadCheckout(
            String eventId,
            String paymentStatus,
            String salonId,
            String tipoCompra,
            String subscriptionId
    ) {
        String subCampo = subscriptionId == null ? "" : "\"subscription\": \"" + subscriptionId + "\",";
        return """
                {
                  "id": "%s",
                  "object": "event",
                  "type": "checkout.session.completed",
                  "data": {
                    "object": {
                      "id": "cs_test_1",
                      "object": "checkout.session",
                      "payment_status": "%s",
                      %s
                      "metadata": {
                        "salonId": "%s",
                        "tipoCompra": "%s"
                      }
                    }
                  }
                }
                """.formatted(eventId, paymentStatus, subCampo, salonId, tipoCompra);
    }

    private String firmarPayload(String payload) {
        long timestamp = RELOJ_FIJO.instant().getEpochSecond();
        String firmado = timestamp + "." + payload;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRETO_WEBHOOK.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(firmado.getBytes(StandardCharsets.UTF_8));
            return "t=" + timestamp + ",v1=" + HexFormat.of().formatHex(hash);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
