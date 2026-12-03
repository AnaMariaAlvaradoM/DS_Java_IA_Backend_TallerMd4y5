package com.devsenior.sillon.pago;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PagoWebhookServiceTest {

    private static final String SECRETO = "whsec_prueba";
    private static final LocalDateTime FECHA_EVENTO = LocalDateTime.of(2026, 10, 20, 10, 30);

    @Mock
    private EventoStripeRepository eventoStripeRepository;

    @Mock
    private SalonRepository salonRepository;

    private WebhookService webhookService;

    @BeforeEach
    void setUp() {
        StripeProperties propiedades = new StripeProperties("sk_test", SECRETO,
                "price_pro", "price_creditos", "http://localhost:12111");
        Clock reloj = Clock.fixed(Instant.parse("2026-10-20T15:30:00Z"), ZoneId.of("America/Bogota"));
        webhookService = new WebhookService(eventoStripeRepository, salonRepository, propiedades, 300, 200, reloj);
    }

    @Test
    void procesaPagoProConVersionDeApiDistintaYSumaCreditos() throws Exception {
        Salon salon = salon(Plan.GRATIS, 10);
        String cuerpo = compraPro("evt_pro_1", "sub_1");
        when(eventoStripeRepository.existsByEventoId("evt_pro_1")).thenReturn(false);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookResponse respuesta = webhookService.procesar(cuerpo, firmar(cuerpo, SECRETO));

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());
        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals("sub_1", salon.getStripeSuscripcionId());
        assertEquals(310, salon.getCreditosIa());

        ArgumentCaptor<EventoStripe> captor = ArgumentCaptor.forClass(EventoStripe.class);
        verify(eventoStripeRepository).save(captor.capture());
        assertEquals("evt_pro_1", captor.getValue().getEventoId());
        assertEquals("checkout.session.completed", captor.getValue().getTipo());
        assertEquals(FECHA_EVENTO, captor.getValue().getFechaRecepcion());
    }

    @Test
    void ignoraEventoRepetidoSinTocarElSalon() throws Exception {
        String cuerpo = compraPro("evt_pro_repetido", "sub_1");
        when(eventoStripeRepository.existsByEventoId("evt_pro_repetido")).thenReturn(true);

        WebhookResponse respuesta = webhookService.procesar(cuerpo, firmar(cuerpo, SECRETO));

        assertTrue(respuesta.recibido());
        assertFalse(respuesta.procesado());
        verify(eventoStripeRepository, never()).save(any(EventoStripe.class));
        verifyNoInteractions(salonRepository);
    }

    @Test
    void procesaPaqueteDeCreditosSinCambiarElPlan() throws Exception {
        Salon salon = salon(Plan.GRATIS, 10);
        String cuerpo = paquete("evt_paquete_1");
        when(eventoStripeRepository.existsByEventoId("evt_paquete_1")).thenReturn(false);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookResponse respuesta = webhookService.procesar(cuerpo, firmar(cuerpo, SECRETO));

        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(210, salon.getCreditosIa());
    }

    @Test
    void cancelacionDevuelveElSalonAGratisYConservaCreditos() throws Exception {
        Salon salon = salon(Plan.PRO, 510);
        salon.setStripeSuscripcionId("sub_1");
        String cuerpo = cancelacion("evt_cancela_1", "sub_1");
        when(eventoStripeRepository.existsByEventoId("evt_cancela_1")).thenReturn(false);
        when(salonRepository.findByStripeSuscripcionId("sub_1")).thenReturn(Optional.of(salon));

        WebhookResponse respuesta = webhookService.procesar(cuerpo, firmar(cuerpo, SECRETO));

        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(510, salon.getCreditosIa());
        assertNull(salon.getStripeSuscripcionId());
    }

    @Test
    void noAplicaUnaCompraSinPagoConfirmadoPeroGuardaElEvento() throws Exception {
        Salon salon = salon(Plan.GRATIS, 10);
        String cuerpo = compraProSinPago("evt_pendiente_1");
        when(eventoStripeRepository.existsByEventoId("evt_pendiente_1")).thenReturn(false);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookResponse respuesta = webhookService.procesar(cuerpo, firmar(cuerpo, SECRETO));

        assertFalse(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(10, salon.getCreditosIa());
        verify(eventoStripeRepository).save(any(EventoStripe.class));
    }

    @Test
    void rechazaFirmaInvalidaSinGuardarNiTocarElSalon() {
        String cuerpo = compraPro("evt_firma_mala", "sub_1");
        String firma = firmarSinExcepcion(cuerpo, "whsec_otro");

        FirmaInvalidaException ex = assertThrows(FirmaInvalidaException.class,
                () -> webhookService.procesar(cuerpo, firma));

        assertEquals(400, ex.getCodigo());
        verifyNoInteractions(eventoStripeRepository, salonRepository);
    }

    @Test
    void rechazaWebhookSinFirma() {
        FirmaInvalidaException ex = assertThrows(FirmaInvalidaException.class,
                () -> webhookService.procesar(compraPro("evt_sin_firma", "sub_1"), null));

        assertEquals(400, ex.getCodigo());
        verifyNoInteractions(eventoStripeRepository, salonRepository);
    }

    private String compraPro(String eventoId, String suscripcionId) {
        return "{\"id\":\"" + eventoId + "\",\"object\":\"event\",\"api_version\":\"2026-09-30.endive\","
                + "\"type\":\"checkout.session.completed\",\"data\":{\"object\":{"
                + "\"id\":\"cs_test_1\",\"object\":\"checkout.session\",\"mode\":\"subscription\","
                + "\"payment_status\":\"paid\",\"subscription\":\"" + suscripcionId + "\","
                + "\"metadata\":{\"salonId\":\"1\",\"tipo\":\"SUSCRIPCION_PRO\"}}}}";
    }

    private String compraProSinPago(String eventoId) {
        return "{\"id\":\"" + eventoId + "\",\"object\":\"event\",\"api_version\":\"2026-09-30.endive\","
                + "\"type\":\"checkout.session.completed\",\"data\":{\"object\":{"
                + "\"id\":\"cs_test_2\",\"object\":\"checkout.session\",\"mode\":\"subscription\","
                + "\"payment_status\":\"unpaid\",\"subscription\":\"sub_2\","
                + "\"metadata\":{\"salonId\":\"1\",\"tipo\":\"SUSCRIPCION_PRO\"}}}}";
    }

    private String paquete(String eventoId) {
        return "{\"id\":\"" + eventoId + "\",\"object\":\"event\",\"api_version\":\"2026-09-30.endive\","
                + "\"type\":\"checkout.session.completed\",\"data\":{\"object\":{"
                + "\"id\":\"cs_test_paquete\",\"object\":\"checkout.session\",\"mode\":\"payment\","
                + "\"payment_status\":\"paid\",\"subscription\":null,"
                + "\"metadata\":{\"salonId\":\"1\",\"tipo\":\"PAQUETE_CREDITOS\"}}}}";
    }

    private String cancelacion(String eventoId, String suscripcionId) {
        return "{\"id\":\"" + eventoId + "\",\"object\":\"event\",\"api_version\":\"2026-09-30.endive\","
                + "\"type\":\"customer.subscription.deleted\",\"data\":{\"object\":{"
                + "\"id\":\"" + suscripcionId + "\",\"object\":\"subscription\",\"status\":\"canceled\"}}}";
    }

    private String firmar(String cuerpo, String secreto) throws Exception {
        return firmarSinExcepcion(cuerpo, secreto);
    }

    private String firmarSinExcepcion(String cuerpo, String secreto) {
        try {
            long marca = Instant.now().getEpochSecond();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String firma = HexFormat.of().formatHex(
                    mac.doFinal((marca + "." + cuerpo).getBytes(StandardCharsets.UTF_8)));
            return "t=" + marca + ",v1=" + firma;
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Salon salon(Plan plan, int creditos) {
        return new Salon("Barbería", "barberia", "Bogotá", "Calle 1", "3001234567",
                plan, creditos, ConfiguracionSalon.porDefecto(), LocalDateTime.of(2026, 10, 20, 9, 0));
    }
}
