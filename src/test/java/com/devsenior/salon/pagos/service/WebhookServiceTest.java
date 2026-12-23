package com.devsenior.salon.pagos.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.devsenior.salon.pagos.model.EventoStripe;
import com.devsenior.salon.pagos.model.Suscripcion;
import com.devsenior.salon.pagos.repository.EventoStripeRepository;
import com.devsenior.salon.pagos.repository.SuscripcionRepository;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.stripe.StripeClient;
import com.stripe.model.Event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import java.util.Optional;
import org.mockito.ArgumentCaptor;

import com.devsenior.salon.pagos.model.EstadoSuscripcion;
import com.devsenior.salon.salon.model.TipoPlan;

import com.stripe.exception.SignatureVerificationException;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WebhookServiceTest {

    private StripeClient stripeClient;
    private EventoStripeRepository eventoStripeRepository;
    private SalonRepository salonRepository;
    private SuscripcionRepository suscripcionRepository;
    private WebhookService webhookService;

    @BeforeEach
    void setUp() {

        stripeClient =
                mock(StripeClient.class);

        eventoStripeRepository =
                mock(EventoStripeRepository.class);

        salonRepository =
                mock(SalonRepository.class);

        suscripcionRepository =
                mock(SuscripcionRepository.class);

        webhookService =
                new WebhookService(
                        stripeClient,
                        eventoStripeRepository,
                        salonRepository,
                        suscripcionRepository);

        ReflectionTestUtils.setField(
                webhookService,
                "webhookSecret",
                "whsec_test");
    }

    @Test
    void eventoRepetidoNoSeProcesaNiSeGuardaOtraVez()
            throws Exception {

        Event evento =
                mock(Event.class);

        when(evento.getId())
                .thenReturn("evt_repetido");

        when(evento.getType())
                .thenReturn("checkout.session.completed");

        when(stripeClient.constructEvent(
                "{}",
                "firma_valida",
                "whsec_test"))
                .thenReturn(evento);

        when(eventoStripeRepository.existsByStripeEventId(
                "evt_repetido"))
                .thenReturn(true);

        webhookService.procesar(
                "{}",
                "firma_valida");

        verify(eventoStripeRepository)
                .existsByStripeEventId(
                        "evt_repetido");

        verify(eventoStripeRepository, never())
                .save(
                        org.mockito.ArgumentMatchers
                                .any(EventoStripe.class));

        verifyNoInteractions(
                salonRepository,
                suscripcionRepository);
    }

    @Test
    void paqueteDeCreditosSumaDoscientosYGuardaElEvento()
            throws Exception {

        Salon salon = new Salon();
        salon.setId(1L);
        salon.setCreditosIa(10);

        Event evento = mock(Event.class);

        when(evento.getId())
                .thenReturn("evt_creditos");

        when(evento.getType())
                .thenReturn("checkout.session.completed");

        String payload = """
            {
              "id": "evt_creditos",
              "type": "checkout.session.completed",
              "data": {
                "object": {
                  "metadata": {
                    "salonId": "1",
                    "tipoCompra": "PAQUETE_CREDITOS"
                  }
                }
              }
            }
            """;

        when(stripeClient.constructEvent(
                payload,
                "firma_valida",
                "whsec_test"))
                .thenReturn(evento);

        when(eventoStripeRepository.existsByStripeEventId(
                "evt_creditos"))
                .thenReturn(false);

        when(salonRepository.findById(1L))
                .thenReturn(Optional.of(salon));

        when(salonRepository.save(any(Salon.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(eventoStripeRepository.save(any(EventoStripe.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        webhookService.procesar(
                payload,
                "firma_valida");

        assertEquals(
                210,
                salon.getCreditosIa());

        verify(salonRepository)
                .save(salon);

        ArgumentCaptor<EventoStripe> eventoCaptor =
                ArgumentCaptor.forClass(EventoStripe.class);

        verify(eventoStripeRepository)
                .save(eventoCaptor.capture());

        EventoStripe eventoGuardado =
                eventoCaptor.getValue();

        assertEquals(
                "evt_creditos",
                eventoGuardado.getStripeEventId());

        assertEquals(
                "checkout.session.completed",
                eventoGuardado.getTipo());

        verifyNoInteractions(
                suscripcionRepository);
    }
    @Test
    void suscripcionProActivaPlanYSumaTrescientosCreditos()
            throws Exception {

        Salon salon = new Salon();
        salon.setId(1L);
        salon.setPlan(TipoPlan.GRATIS);
        salon.setCreditosIa(10);

        Event evento = mock(Event.class);

        when(evento.getId())
                .thenReturn("evt_suscripcion_pro");

        when(evento.getType())
                .thenReturn("checkout.session.completed");

        String payload = """
            {
              "id": "evt_suscripcion_pro",
              "type": "checkout.session.completed",
              "data": {
                "object": {
                  "customer": "cus_prueba",
                  "subscription": "sub_prueba",
                  "metadata": {
                    "salonId": "1",
                    "tipoCompra": "SUSCRIPCION_PRO"
                  }
                }
              }
            }
            """;

        when(stripeClient.constructEvent(
                payload,
                "firma_valida",
                "whsec_test"))
                .thenReturn(evento);

        when(eventoStripeRepository.existsByStripeEventId(
                "evt_suscripcion_pro"))
                .thenReturn(false);

        when(salonRepository.findById(1L))
                .thenReturn(Optional.of(salon));

        when(suscripcionRepository.findBySalonId(1L))
                .thenReturn(Optional.empty());

        when(salonRepository.save(any(Salon.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(suscripcionRepository.save(any(Suscripcion.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(eventoStripeRepository.save(any(EventoStripe.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        webhookService.procesar(
                payload,
                "firma_valida");

        assertEquals(
                TipoPlan.PRO,
                salon.getPlan());

        assertEquals(
                310,
                salon.getCreditosIa());

        ArgumentCaptor<Suscripcion> suscripcionCaptor =
                ArgumentCaptor.forClass(Suscripcion.class);

        verify(suscripcionRepository)
                .save(suscripcionCaptor.capture());

        Suscripcion suscripcionGuardada =
                suscripcionCaptor.getValue();

        assertEquals(
                salon,
                suscripcionGuardada.getSalon());

        assertEquals(
                EstadoSuscripcion.ACTIVA,
                suscripcionGuardada.getEstado());

        assertEquals(
                "cus_prueba",
                suscripcionGuardada.getStripeCustomerId());

        assertEquals(
                "sub_prueba",
                suscripcionGuardada.getStripeSubscriptionId());

        verify(salonRepository)
                .save(salon);

        verify(eventoStripeRepository)
                .save(any(EventoStripe.class));
    }

    @Test
    void cancelacionDevuelveSalonAGratisYConservaCreditos()
            throws Exception {

        Salon salon = new Salon();
        salon.setId(1L);
        salon.setPlan(TipoPlan.PRO);
        salon.setCreditosIa(310);

        Suscripcion suscripcion = new Suscripcion();
        suscripcion.setId(5L);
        suscripcion.setSalon(salon);
        suscripcion.setEstado(EstadoSuscripcion.ACTIVA);
        suscripcion.setStripeSubscriptionId("sub_cancelada");

        Event evento = mock(Event.class);

        when(evento.getId())
                .thenReturn("evt_cancelacion");

        when(evento.getType())
                .thenReturn("customer.subscription.deleted");

        String payload = """
            {
              "id": "evt_cancelacion",
              "type": "customer.subscription.deleted",
              "data": {
                "object": {
                  "id": "sub_cancelada"
                }
              }
            }
            """;

        when(stripeClient.constructEvent(
                payload,
                "firma_valida",
                "whsec_test"))
                .thenReturn(evento);

        when(eventoStripeRepository.existsByStripeEventId(
                "evt_cancelacion"))
                .thenReturn(false);

        when(suscripcionRepository.findByStripeSubscriptionId(
                "sub_cancelada"))
                .thenReturn(Optional.of(suscripcion));

        when(salonRepository.save(any(Salon.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(suscripcionRepository.save(any(Suscripcion.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(eventoStripeRepository.save(any(EventoStripe.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        webhookService.procesar(
                payload,
                "firma_valida");

        assertEquals(
                TipoPlan.GRATIS,
                salon.getPlan());

        assertEquals(
                310,
                salon.getCreditosIa());

        assertEquals(
                EstadoSuscripcion.CANCELADA,
                suscripcion.getEstado());

        verify(salonRepository)
                .save(salon);

        verify(suscripcionRepository)
                .save(suscripcion);

        verify(eventoStripeRepository)
                .save(any(EventoStripe.class));
    }

    @Test
    void firmaInvalidaNoProcesaNiGuardaNada()
            throws Exception {

        SignatureVerificationException errorFirma =
                mock(SignatureVerificationException.class);

        when(stripeClient.constructEvent(
                "{}",
                "firma_invalida",
                "whsec_test"))
                .thenThrow(errorFirma);

        assertThrows(
                SignatureVerificationException.class,
                () -> webhookService.procesar(
                        "{}",
                        "firma_invalida"));

        verifyNoInteractions(
                eventoStripeRepository,
                salonRepository,
                suscripcionRepository);
    }
}