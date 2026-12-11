package com.devsenior.sillon.pago;

import com.devsenior.sillon.compartido.excepciones.FirmaInvalidaException;
import com.devsenior.sillon.pago.dto.WebhookResponse;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

import com.stripe.Stripe;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WebhookServiceTest {

    private EventoStripeRepository eventoStripeRepository;
    private SalonRepository salonRepository;
    private EntityManager entityManager;
    private PlatformTransactionManager transactionManager;
    private TransactionStatus transactionStatus;

    private WebhookService webhookService;

    private Salon salon;
    private Clock clock;

    private static final Long SALON_ID = 1L;

    private static final String EVENTO_ID =
            "evt_prueba_001";

    private static final String SUSCRIPCION_ID =
            "sub_prueba_001";

    private static final String SECRETO_PRUEBA =
            "whsec_exclusivo_para_tests";

    private static final int CREDITOS_PRO = 300;
    private static final int CREDITOS_PAQUETE = 200;

    @BeforeEach
    void configurar() {

        eventoStripeRepository =
                mock(EventoStripeRepository.class);

        salonRepository = mock(SalonRepository.class);

        entityManager = mock(EntityManager.class);

        transactionManager =
                mock(PlatformTransactionManager.class);

        transactionStatus = mock(TransactionStatus.class);

        when(transactionManager.getTransaction(any()))
                .thenReturn(transactionStatus);

        clock = Clock.fixed(
                Instant.parse("2026-12-07T15:00:00Z"),
                ZoneId.of("America/Bogota")
        );

        StripeProperties stripeProperties =
                new StripeProperties();

        stripeProperties.setSecretoWebhook(
                SECRETO_PRUEBA
        );

        webhookService = new WebhookService(
                stripeProperties,
                eventoStripeRepository,
                salonRepository,
                new PagoMapper(),
                entityManager,
                transactionManager,
                clock,
                CREDITOS_PRO,
                CREDITOS_PAQUETE
        );

        salon = new Salon();

        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(10);

        when(salonRepository.findSalonById(SALON_ID))
                .thenReturn(Optional.of(salon));
    }

    // WH01

    @Test
    void debeActivarProYSumar300Creditos() {

        String cuerpo = crearEventoCompra(
                TipoCompra.SUSCRIPCION_PRO,
                "paid"
        );

        WebhookResponse respuesta = procesar(cuerpo);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());

        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals(310, salon.getCreditosIa());

        assertEquals(
                SUSCRIPCION_ID,
                salon.getStripeSuscripcionId()
        );

        verificarRegistro(
                "checkout.session.completed"
        );

        InOrder orden = inOrder(
                entityManager,
                salonRepository,
                transactionManager
        );

        orden.verify(transactionManager)
                .getTransaction(any());

        orden.verify(entityManager)
                .persist(any(EventoStripe.class));

        orden.verify(entityManager).flush();

        orden.verify(salonRepository)
                .findSalonById(SALON_ID);

        orden.verify(salonRepository).save(salon);

        orden.verify(transactionManager)
                .commit(transactionStatus);
    }

    // WH02

    @Test
    void debeSumar200CreditosSinCambiarPlan() {

        String cuerpo = crearEventoCompra(
                TipoCompra.PAQUETE_CREDITOS,
                "paid"
        );

        WebhookResponse respuesta = procesar(cuerpo);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());

        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(210, salon.getCreditosIa());

        assertNull(salon.getStripeSuscripcionId());

        verificarRegistro(
                "checkout.session.completed"
        );

        verify(salonRepository, times(1))
                .save(salon);

        verify(transactionManager)
                .commit(transactionStatus);
    }

    // WH03

    @Test
    void noDebeProcesarDosVecesElMismoEvento() {

        when(eventoStripeRepository.existsById(EVENTO_ID))
                .thenReturn(false, true);

        String cuerpo = crearEventoCompra(
                TipoCompra.SUSCRIPCION_PRO,
                "paid"
        );

        WebhookResponse primera = procesar(cuerpo);

        WebhookResponse segunda = procesar(cuerpo);

        assertTrue(primera.recibido());
        assertTrue(primera.procesado());

        assertTrue(segunda.recibido());
        assertFalse(segunda.procesado());

        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals(310, salon.getCreditosIa());

        verify(eventoStripeRepository, times(2))
                .existsById(EVENTO_ID);

        verify(entityManager, times(1))
                .persist(any(EventoStripe.class));

        verify(entityManager, times(1)).flush();

        verify(salonRepository, times(1))
                .findSalonById(SALON_ID);

        verify(salonRepository, times(1))
                .save(salon);
    }

    // WH04

    @Test
    void debeVolverAGratisConservandoCreditos() {

        salon.setPlan(Plan.PRO);
        salon.setCreditosIa(275);

        salon.setStripeSuscripcionId(
                SUSCRIPCION_ID
        );

        when(salonRepository
                .findSalonByStripeSuscripcionId(
                        SUSCRIPCION_ID
                ))
                .thenReturn(Optional.of(salon));

        String objeto = """
                {
                    "id": "%s",
                    "object": "subscription",
                    "status": "canceled"
                }
                """.formatted(SUSCRIPCION_ID);

        String cuerpo = crearEvento(
                "customer.subscription.deleted",
                objeto
        );

        WebhookResponse respuesta = procesar(cuerpo);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());

        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(275, salon.getCreditosIa());

        assertNull(salon.getStripeSuscripcionId());

        verificarRegistro(
                "customer.subscription.deleted"
        );

        verify(salonRepository)
                .findSalonByStripeSuscripcionId(
                        SUSCRIPCION_ID
                );

        verify(salonRepository).save(salon);

        verify(transactionManager)
                .commit(transactionStatus);
    }

    // WH05

    @Test
    void debeRechazarFirmaFalsa() {

        String cuerpo = crearEventoCompra(
                TipoCompra.SUSCRIPCION_PRO,
                "paid"
        );

        String firmaFalsa = generarFirma(
                cuerpo,
                "whsec_secreto_incorrecto"
        );

        assertThrows(
                FirmaInvalidaException.class,
                () -> webhookService.procesarWebhook(
                        cuerpo,
                        firmaFalsa
                )
        );

        verificarSalonSinCambios();

        verifyNoInteractions(
                eventoStripeRepository,
                salonRepository,
                entityManager,
                transactionManager
        );
    }

    // WH06

    @Test
    void debeRechazarFirmaAusente() {

        String cuerpo = crearEventoCompra(
                TipoCompra.SUSCRIPCION_PRO,
                "paid"
        );

        assertThrows(
                FirmaInvalidaException.class,
                () -> webhookService.procesarWebhook(
                        cuerpo,
                        null
                )
        );

        assertThrows(
                FirmaInvalidaException.class,
                () -> webhookService.procesarWebhook(
                        cuerpo,
                        " "
                )
        );

        verificarSalonSinCambios();

        verifyNoInteractions(
                eventoStripeRepository,
                salonRepository,
                entityManager,
                transactionManager
        );
    }

    // WH07

    @Test
    void noDebeAcreditarUnaSesionNoPagada() {

        String cuerpo = crearEventoCompra(
                TipoCompra.SUSCRIPCION_PRO,
                "unpaid"
        );

        WebhookResponse respuesta = procesar(cuerpo);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());

        verificarSalonSinCambios();

        verificarRegistro(
                "checkout.session.completed"
        );

        verifyNoInteractions(salonRepository);

        verify(transactionManager)
                .commit(transactionStatus);
    }

    // WH08

    @Test
    void noDebeModificarSalonConEventoSinEfectos() {

        String objeto = """
                {
                    "id": "cus_prueba_001",
                    "object": "customer"
                }
                """;

        String cuerpo = crearEvento(
                "customer.created",
                objeto
        );

        WebhookResponse respuesta = procesar(cuerpo);

        assertTrue(respuesta.recibido());
        assertTrue(respuesta.procesado());

        verificarSalonSinCambios();

        verificarRegistro("customer.created");

        verifyNoInteractions(salonRepository);

        verify(transactionManager)
                .commit(transactionStatus);
    }

    // WH09

    @Test
    void noDebeAcreditarSiOtraTransaccionProcesoEvento() {

        when(eventoStripeRepository.existsById(EVENTO_ID))
                .thenReturn(false, true);

        doThrow(new DataIntegrityViolationException(
                "Evento duplicado de prueba"
        )).when(entityManager).flush();

        String cuerpo = crearEventoCompra(
                TipoCompra.SUSCRIPCION_PRO,
                "paid"
        );

        WebhookResponse respuesta = procesar(cuerpo);

        assertTrue(respuesta.recibido());
        assertFalse(respuesta.procesado());

        verificarSalonSinCambios();

        verifyNoInteractions(salonRepository);

        InOrder orden = inOrder(
                eventoStripeRepository,
                entityManager,
                transactionManager
        );

        orden.verify(transactionManager)
                .getTransaction(any());

        orden.verify(eventoStripeRepository)
                .existsById(EVENTO_ID);

        orden.verify(entityManager)
                .persist(any(EventoStripe.class));

        orden.verify(entityManager).flush();

        orden.verify(transactionManager)
                .rollback(transactionStatus);

        orden.verify(eventoStripeRepository)
                .existsById(EVENTO_ID);

        verify(transactionManager, never())
                .commit(any());
    }

    // Metodos auxiliares

    private WebhookResponse procesar(String cuerpo) {

        String firma = generarFirma(
                cuerpo,
                SECRETO_PRUEBA
        );

        return webhookService.procesarWebhook(
                cuerpo,
                firma
        );
    }

    private String crearEventoCompra(
            TipoCompra tipo,
            String estadoPago) {

        String modo =
                tipo == TipoCompra.SUSCRIPCION_PRO
                        ? "subscription"
                        : "payment";

        String suscripcion =
                tipo == TipoCompra.SUSCRIPCION_PRO
                        ? "\"" + SUSCRIPCION_ID + "\""
                        : "null";

        String objeto = """
                {
                    "id": "cs_test_prueba_001",
                    "object": "checkout.session",
                    "mode": "%s",
                    "payment_status": "%s",
                    "subscription": %s,
                    "metadata": {
                        "salonId": "%s",
                        "tipo": "%s"
                    }
                }
                """.formatted(
                modo,
                estadoPago,
                suscripcion,
                SALON_ID,
                tipo.name()
        );

        return crearEvento(
                "checkout.session.completed",
                objeto
        );
    }

    private String crearEvento(
            String tipo,
            String objeto) {

        return """
                {
                    "id": "%s",
                    "object": "event",
                    "api_version": "%s",
                    "created": %d,
                    "livemode": false,
                    "type": "%s",
                    "data": {
                        "object": %s
                    }
                }
                """.formatted(
                EVENTO_ID,
                Stripe.API_VERSION,
                clock.instant().getEpochSecond(),
                tipo,
                objeto
        );
    }

    private String generarFirma(
            String cuerpo,
            String secreto) {

        try {

            long timestamp =
                    Instant.now().getEpochSecond();

            String contenidoFirmado =
                    timestamp + "." + cuerpo;

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec llave = new SecretKeySpec(
                    secreto.getBytes(
                            StandardCharsets.UTF_8
                    ),
                    "HmacSHA256"
            );

            mac.init(llave);

            byte[] resultado = mac.doFinal(
                    contenidoFirmado.getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            String firma =
                    HexFormat.of().formatHex(resultado);

            return "t=" + timestamp + ",v1=" + firma;

        } catch (Exception e) {

            throw new IllegalStateException(
                    "No fue posible generar la firma de prueba",
                    e
            );
        }
    }

    private void verificarRegistro(String tipo) {

        ArgumentCaptor<EventoStripe> captor =
                ArgumentCaptor.forClass(
                        EventoStripe.class
                );

        verify(entityManager, times(1))
                .persist(captor.capture());

        EventoStripe registro = captor.getValue();

        assertEquals(EVENTO_ID, registro.getId());
        assertEquals(tipo, registro.getTipo());

        assertEquals(
                LocalDateTime.now(clock),
                registro.getFechaProcesado()
        );

        verify(entityManager, times(1)).flush();
    }

    private void verificarSalonSinCambios() {

        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(10, salon.getCreditosIa());

        assertNull(salon.getStripeSuscripcionId());
    }
}