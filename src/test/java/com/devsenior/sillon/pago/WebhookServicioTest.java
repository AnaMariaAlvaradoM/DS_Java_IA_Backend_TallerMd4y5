package com.devsenior.sillon.pago;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.stripe.StripeClient;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.StripeObject;
import com.stripe.model.Subscription;
import com.stripe.model.checkout.Session;

class WebhookServicioTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 23, 10, 0);

    private StripeClient stripeClient;
    private EventoStripeRepository eventoRepository;
    private SalonRepository salonRepository;
    private WebhookServicio servicio;

    private Salon salon;

    @BeforeEach
    void setUp() {
        stripeClient = mock(StripeClient.class);
        eventoRepository = mock(EventoStripeRepository.class);
        salonRepository = mock(SalonRepository.class);
        StripePropiedades propiedades = new StripePropiedades("sk_test_x", "whsec_prueba",
                "price_pro", "price_creditos", "http://localhost:12111");
        Clock reloj = Clock.fixed(Instant.parse("2026-11-23T15:00:00Z"),
                ZoneId.of("America/Bogota"));
        servicio = new WebhookServicio(stripeClient, propiedades, eventoRepository,
                salonRepository, reloj);

        salon = new Salon();
        salon.setId(1L);
        salon.setNombre("Barberia Central");
        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(100);
    }

    @Test
    void firmaInvalidaGeneraFirmaInvalidaException() throws Exception {
        when(stripeClient.constructEvent(anyString(), anyString(), anyString()))
                .thenThrow(new SignatureVerificationException("firma mala", "stripe-signature"));

        FirmaInvalidaException excepcion = assertThrows(FirmaInvalidaException.class,
                () -> servicio.procesar("payload", "firma"));
        assertInstanceOf(SignatureVerificationException.class, excepcion.getCause());
        verifyNoInteractions(eventoRepository, salonRepository);
    }

    @Test
    void eventoRepetidoNoSeVuelveAProcesar() throws Exception {
        Event evento = evento("evt_1", "checkout.session.completed", sesionPago(
                Map.of("salonId", "1", "tipo", "SUSCRIPCION_PRO")));
        when(stripeClient.constructEvent(anyString(), anyString(), anyString()))
                .thenReturn(evento);
        when(eventoRepository.existsByStripeEventId("evt_1")).thenReturn(true);

        WebhookRespuesta respuesta = servicio.procesar("payload", "firma");

        assertTrue(respuesta.recibido());
        assertFalse(respuesta.procesado());
        verify(eventoRepository, never()).save(any(EventoStripe.class));
        verifyNoInteractions(salonRepository);
    }

    @Test
    void pagoDeSuscripcionProActivaElPlanYSumaCreditos() throws Exception {
        Event evento = evento("evt_2", "checkout.session.completed", sesionPago(
                Map.of("salonId", "1", "tipo", "SUSCRIPCION_PRO")));
        when(stripeClient.constructEvent(anyString(), anyString(), anyString()))
                .thenReturn(evento);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookRespuesta respuesta = servicio.procesar("payload", "firma");

        assertTrue(respuesta.procesado());
        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals(400, salon.getCreditosIa());
        assertEquals("sub_abc", salon.getStripeSuscripcionId());
        verify(eventoRepository).save(argThat(registro ->
                "evt_2".equals(registro.getStripeEventId())
                        && "checkout.session.completed".equals(registro.getTipo())
                        && AHORA.equals(registro.getFechaCreacion())));
    }

    @Test
    void pagoDePaqueteDeCreditosSoloSumaCreditos() throws Exception {
        Event evento = evento("evt_3", "checkout.session.completed", sesionPago(
                Map.of("salonId", "1", "tipo", "PAQUETE_CREDITOS")));
        when(stripeClient.constructEvent(anyString(), anyString(), anyString()))
                .thenReturn(evento);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookRespuesta respuesta = servicio.procesar("payload", "firma");

        assertTrue(respuesta.procesado());
        assertEquals(300, salon.getCreditosIa());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertNull(salon.getStripeSuscripcionId());
    }

    @Test
    void cancelacionDeSuscripcionVuelveAlPlanGratis() throws Exception {
        salon.setPlan(Plan.PRO);
        salon.setCreditosIa(400);
        salon.setStripeSuscripcionId("sub_abc");
        Subscription suscripcion = new Subscription();
        suscripcion.setId("sub_abc");
        Event evento = evento("evt_4", "customer.subscription.deleted", suscripcion);
        when(stripeClient.constructEvent(anyString(), anyString(), anyString()))
                .thenReturn(evento);
        when(salonRepository.findByStripeSuscripcionId("sub_abc"))
                .thenReturn(Optional.of(salon));

        WebhookRespuesta respuesta = servicio.procesar("payload", "firma");

        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertNull(salon.getStripeSuscripcionId());
        verify(salonRepository).save(salon);
    }

    @Test
    void eventoDesconocidoSeRegistraSinCambiarElSalon() throws Exception {
        Event evento = evento("evt_5", "invoice.payment_succeeded", sesionPago(
                Map.of("salonId", "1", "tipo", "SUSCRIPCION_PRO")));
        when(stripeClient.constructEvent(anyString(), anyString(), anyString()))
                .thenReturn(evento);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        WebhookRespuesta respuesta = servicio.procesar("payload", "firma");

        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(100, salon.getCreditosIa());
        verify(eventoRepository).save(any(EventoStripe.class));
    }

    private static Event evento(String id, String tipo, StripeObject objeto) throws Exception {
        Event evento = mock(Event.class);
        EventDataObjectDeserializer deserializador = mock(EventDataObjectDeserializer.class);
        when(evento.getId()).thenReturn(id);
        when(evento.getType()).thenReturn(tipo);
        when(evento.getDataObjectDeserializer()).thenReturn(deserializador);
        when(deserializador.deserializeUnsafe()).thenReturn(objeto);
        return evento;
    }

    private static Session sesionPago(Map<String, String> metadata) {
        Session sesion = new Session();
        sesion.setPaymentStatus("paid");
        sesion.setSubscription("sub_abc");
        sesion.setMetadata(metadata);
        return sesion;
    }
}
