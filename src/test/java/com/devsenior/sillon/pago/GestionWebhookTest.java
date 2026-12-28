package com.devsenior.sillon.pago;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.devsenior.sillon.apoyo.DatosPrueba;
import com.devsenior.sillon.compartido.FirmaInvalidaException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GestionWebhookTest {

    private static final String SECRETO = "whsec_secreto_de_prueba";
    private static final String SESION_PRO = "{\"id\":\"cs_1\",\"object\":\"checkout.session\",\"payment_status\":\"paid\","
            + "\"subscription\":\"sub_1\",\"client_reference_id\":\"1\","
            + "\"metadata\":{\"salonId\":\"1\",\"tipo\":\"SUSCRIPCION_PRO\"}}";
    private static final String SESION_PAQUETE = "{\"id\":\"cs_2\",\"object\":\"checkout.session\",\"payment_status\":\"paid\","
            + "\"client_reference_id\":\"1\",\"metadata\":{\"salonId\":\"1\",\"tipo\":\"PAQUETE_CREDITOS\"}}";
    private static final String SESION_SIN_PAGAR = "{\"id\":\"cs_3\",\"object\":\"checkout.session\",\"payment_status\":\"unpaid\","
            + "\"client_reference_id\":\"1\",\"metadata\":{\"salonId\":\"1\",\"tipo\":\"PAQUETE_CREDITOS\"}}";
    private static final String SUSCRIPCION = "{\"id\":\"sub_1\",\"object\":\"subscription\"}";

    @Mock
    private EventoStripeRepositorio eventos;
    @Mock
    private SalonRepositorio salones;

    private GestionWebhook webhook;
    private Salon salon;

    @BeforeEach
    void preparar() {
        PropiedadesStripe propiedades = new PropiedadesStripe();
        propiedades.setSecretoWebhook(SECRETO);
        webhook = new GestionWebhook(propiedades, eventos, salones, DatosPrueba.reloj(), 300, 200);
        salon = DatosPrueba.salon(1L);
        when(salones.findById(1L)).thenReturn(Optional.of(salon));
        when(eventos.existsById(anyString())).thenReturn(false);
    }

    private String evento(String id, String tipo, String objeto) {
        return "{\"id\":\"" + id + "\",\"object\":\"event\",\"api_version\":\"2020-08-27\",\"type\":\"" + tipo
                + "\",\"data\":{\"object\":" + objeto + "}}";
    }

    private String firmar(String cuerpo) throws Exception {
        long t = Instant.now().getEpochSecond();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRETO.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String firma = HexFormat.of().formatHex(mac.doFinal((t + "." + cuerpo).getBytes(StandardCharsets.UTF_8)));
        return "t=" + t + ",v1=" + firma;
    }

    @Test
    void firmaFalsaSeRechaza() {
        assertThrows(FirmaInvalidaException.class, () -> webhook.procesar("{}", "t=1,v1=falsa"));
    }

    @Test
    void sinFirmaSeRechaza() {
        assertThrows(FirmaInvalidaException.class, () -> webhook.procesar("{}", null));
    }

    @Test
    void pagoProActivaElPlanYSumaCreditos() throws Exception {
        String cuerpo = evento("evt_pro", "checkout.session.completed", SESION_PRO);

        WebhookRespuesta r = webhook.procesar(cuerpo, firmar(cuerpo));

        assertTrue(r.procesado());
        assertEquals(Plan.PRO, salon.getPlan());
        assertEquals(310, salon.getCreditosIa());
        assertEquals("sub_1", salon.getStripeSuscripcionId());
        verify(eventos).save(any(EventoStripe.class));
    }

    @Test
    void paqueteDeCreditosSoloSumaCreditos() throws Exception {
        String cuerpo = evento("evt_paquete", "checkout.session.completed", SESION_PAQUETE);

        webhook.procesar(cuerpo, firmar(cuerpo));

        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(210, salon.getCreditosIa());
    }

    @Test
    void eventoRepetidoNoSeAplicaDeNuevo() throws Exception {
        when(eventos.existsById("evt_repetido")).thenReturn(true);
        String cuerpo = evento("evt_repetido", "checkout.session.completed", SESION_PRO);

        WebhookRespuesta r = webhook.procesar(cuerpo, firmar(cuerpo));

        assertFalse(r.procesado());
        assertEquals(10, salon.getCreditosIa());
        assertEquals(Plan.GRATIS, salon.getPlan());
        verify(salones, never()).save(any());
    }

    @Test
    void cancelacionDeLaSuscripcionVuelveAGratisYConservaCreditos() throws Exception {
        salon.setPlan(Plan.PRO);
        salon.setCreditosIa(310);
        salon.setStripeSuscripcionId("sub_1");
        when(salones.findByStripeSuscripcionId("sub_1")).thenReturn(Optional.of(salon));
        String cuerpo = evento("evt_cancelado", "customer.subscription.deleted", SUSCRIPCION);

        webhook.procesar(cuerpo, firmar(cuerpo));

        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(310, salon.getCreditosIa());
    }

    @Test
    void pagoSinConfirmarNoCambiaNada() throws Exception {
        String cuerpo = evento("evt_sin_pagar", "checkout.session.completed", SESION_SIN_PAGAR);

        webhook.procesar(cuerpo, firmar(cuerpo));

        assertEquals(10, salon.getCreditosIa());
        assertEquals(Plan.GRATIS, salon.getPlan());
    }
}
