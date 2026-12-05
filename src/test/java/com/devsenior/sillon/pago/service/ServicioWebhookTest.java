package com.devsenior.sillon.pago.service;

import com.devsenior.sillon.compartido.excepcion.FirmaInvalidaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.pago.config.PropiedadesStripe;
import com.devsenior.sillon.pago.dto.RespuestaWebhook;
import com.devsenior.sillon.pago.model.EventoStripe;
import com.devsenior.sillon.pago.repository.EventoStripeRepository;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.stripe.StripeClient;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.Subscription;
import com.stripe.model.checkout.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioWebhookTest {

    @Mock
    private StripeClient stripeClient;

    @Mock
    private EventoStripeRepository eventoStripeRepository;

    @Mock
    private SalonRepository salonRepository;

    private PropiedadesStripe propiedadesStripe;
    private Clock reloj;
    private ServicioWebhook servicioWebhook;

    @BeforeEach
    void configurar() {
        propiedadesStripe = new PropiedadesStripe(
                "https://api.stripe.com",
                "sk_test_123",
                "whsec_test_123",
                "price_pro_test",
                "price_paquete_test"
        );
        reloj = Clock.fixed(Instant.parse("2026-10-20T15:30:00Z"), ZoneId.of("America/Bogota"));
        servicioWebhook = new ServicioWebhook(
                stripeClient,
                propiedadesStripe,
                eventoStripeRepository,
                salonRepository,
                reloj,
                300,
                200
        );
    }

    @Test
    void procesarSinFirmaDebeLanzar400SinTocarRepositorios() {
        assertThrows(FirmaInvalidaException.class, () -> servicioWebhook.procesar("{}", null));
        assertThrows(FirmaInvalidaException.class, () -> servicioWebhook.procesar("{}", "   "));
        verifyNoInteractions(eventoStripeRepository, salonRepository);
    }

    @Test
    void procesarConFirmaInvalidaDebeLanzar400() throws Exception {
        when(stripeClient.constructEvent("{}", "firma_mala", "whsec_test_123"))
                .thenThrow(new SignatureVerificationException("Firma inválida", "firma_mala"));

        assertThrows(FirmaInvalidaException.class, () -> servicioWebhook.procesar("{}", "firma_mala"));
        verifyNoInteractions(eventoStripeRepository, salonRepository);
    }

    @Test
    void procesarEventoRepetidoDebeResponderProcesadoFalseSinTocarNada() throws Exception {
        Event evento = mock(Event.class);
        when(evento.getId()).thenReturn("evt_duplicado");
        when(stripeClient.constructEvent("payload", "firma", "whsec_test_123")).thenReturn(evento);
        when(eventoStripeRepository.existsByStripeEventId("evt_duplicado")).thenReturn(true);

        RespuestaWebhook respuesta = servicioWebhook.procesar("payload", "firma");

        assertTrue(respuesta.recibido());
        assertFalse(respuesta.procesado());
        verify(eventoStripeRepository, never()).save(any());
        verifyNoInteractions(salonRepository);
    }

    @Test
    void checkoutCompletedPaidSuscripcionProDebeActivarProSumar300YGuardarEvento() throws Exception {
        Salon salon = crearSalon(10L, Plan.GRATIS, 10, null);
        Session sesion = new Session();
        sesion.setPaymentStatus("paid");
        sesion.setSubscription("sub_pro_123");
        sesion.setMetadata(Map.of("salonId", "10", "tipoCompra", "SUSCRIPCION_PRO"));

        Event evento = crearEventoMock("evt_pro_1", "checkout.session.completed", sesion);
        when(stripeClient.constructEvent("payload", "firma", "whsec_test_123")).thenReturn(evento);
        when(eventoStripeRepository.existsByStripeEventId("evt_pro_1")).thenReturn(false);
        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));

        RespuestaWebhook respuesta = servicioWebhook.procesar("payload", "firma");

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());
        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals("sub_pro_123", salon.getStripeSuscripcionId());
        assertEquals(310, salon.getCreditosIa());
        verify(salonRepository).save(salon);

        ArgumentCaptor<EventoStripe> captor = ArgumentCaptor.forClass(EventoStripe.class);
        verify(eventoStripeRepository).save(captor.capture());
        assertEquals("evt_pro_1", captor.getValue().getStripeEventId());
        assertEquals("checkout.session.completed", captor.getValue().getTipo());
        assertEquals(LocalDateTime.now(reloj), captor.getValue().getFechaProcesado());
    }

    @Test
    void checkoutCompletedPaidPaqueteCreditosDebeSumar200YGuardarEvento() throws Exception {
        Salon salon = crearSalon(12L, Plan.GRATIS, 5, null);
        Session sesion = new Session();
        sesion.setPaymentStatus("paid");
        sesion.setMetadata(Map.of("salonId", "12", "tipoCompra", "PAQUETE_CREDITOS"));

        Event evento = crearEventoMock("evt_cred_1", "checkout.session.completed", sesion);
        when(stripeClient.constructEvent("payload", "firma", "whsec_test_123")).thenReturn(evento);
        when(eventoStripeRepository.existsByStripeEventId("evt_cred_1")).thenReturn(false);
        when(salonRepository.findById(12L)).thenReturn(Optional.of(salon));

        RespuestaWebhook respuesta = servicioWebhook.procesar("payload", "firma");

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(205, salon.getCreditosIa());
        verify(salonRepository).save(salon);
        verify(eventoStripeRepository).save(any(EventoStripe.class));
    }

    @Test
    void subscriptionDeletedDebeVolverAGratisConservandoCreditos() throws Exception {
        Salon salon = crearSalon(15L, Plan.PRO, 240, "sub_cancelada");
        Subscription suscripcion = new Subscription();
        suscripcion.setId("sub_cancelada");

        Event evento = crearEventoMock("evt_del_1", "customer.subscription.deleted", suscripcion);
        when(stripeClient.constructEvent("payload", "firma", "whsec_test_123")).thenReturn(evento);
        when(eventoStripeRepository.existsByStripeEventId("evt_del_1")).thenReturn(false);
        when(salonRepository.findByStripeSuscripcionId("sub_cancelada")).thenReturn(Optional.of(salon));

        RespuestaWebhook respuesta = servicioWebhook.procesar("payload", "firma");

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertNull(salon.getStripeSuscripcionId());
        assertEquals(240, salon.getCreditosIa());
        verify(salonRepository).save(salon);
        verify(eventoStripeRepository).save(any(EventoStripe.class));
    }

    @Test
    void siFallaAlBuscarSalonNoDebeGuardarEventoParaPermitirReintento() throws Exception {
        Session sesion = new Session();
        sesion.setPaymentStatus("paid");
        sesion.setMetadata(Map.of("salonId", "999", "tipoCompra", "PAQUETE_CREDITOS"));

        Event evento = crearEventoMock("evt_err_1", "checkout.session.completed", sesion);
        when(stripeClient.constructEvent("payload", "firma", "whsec_test_123")).thenReturn(evento);
        when(eventoStripeRepository.existsByStripeEventId("evt_err_1")).thenReturn(false);
        when(salonRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicioWebhook.procesar("payload", "firma"));
        verify(eventoStripeRepository, never()).save(any());
    }

    private Event crearEventoMock(String id, String tipo, com.stripe.model.StripeObject objeto) {
        Event evento = mock(Event.class);
        EventDataObjectDeserializer deserializador = mock(EventDataObjectDeserializer.class);
        when(evento.getId()).thenReturn(id);
        when(evento.getType()).thenReturn(tipo);
        when(evento.getDataObjectDeserializer()).thenReturn(deserializador);
        when(deserializador.getObject()).thenReturn(Optional.of(objeto));
        return evento;
    }

    private Salon crearSalon(Long id, Plan plan, int creditos, String stripeSuscripcionId) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setPlan(plan);
        salon.setCreditosIa(creditos);
        salon.setStripeSuscripcionId(stripeSuscripcionId);
        return salon;
    }
}
