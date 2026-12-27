package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.devsenior.sillon.pago.EventoStripeRepository;
import com.devsenior.sillon.pago.FirmaStripe;
import com.devsenior.sillon.pago.PasarelaStripe;
import com.devsenior.sillon.pago.SesionPagoRespuesta;
import com.devsenior.sillon.pago.TipoCompra;

import tools.jackson.databind.JsonNode;

/** Pagos y avisos firmados, con MySQL. La pasarela es simulada: nunca se llama a Stripe. */
@TestPropertySource(properties = "sillon.stripe.secreto-webhook=" + WebhookStripeTest.SECRETO)
class WebhookStripeTest extends PruebaDeAgenda {

    static final String SECRETO = "secreto-de-prueba";

    private final String sufijo = UUID.randomUUID().toString();
    private final String suscripcion = "sub_" + sufijo;

    @MockitoBean
    private PasarelaStripe pasarelaStripe;

    @MockitoSpyBean
    private EventoStripeRepository eventoStripeRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private long salonId;

    @BeforeEach
    void buscarSalon() throws Exception {
        salonId = salon().get("id").asLong();
    }

    @AfterEach
    void borrarEventosCreados() {
        jdbc.update("delete from eventos_stripe where id like ?", "%" + sufijo);
    }

    @Test
    void elPagoProActivaElPlanUnaSolaVezYCancelarConservaLosCreditos() throws Exception {
        when(pasarelaStripe.crearSesion(any(), anyLong(), any()))
                .thenReturn(new SesionPagoRespuesta(TipoCompra.SUSCRIPCION_PRO, "cs_1", "https://pago.test"));
        assertThat(leer(pagar("suscripcion", camilo), 200).get("urlPago").asString()).isEqualTo("https://pago.test");
        verify(pasarelaStripe).crearSesion(eq(TipoCompra.SUSCRIPCION_PRO), eq(salonId), any());

        assertThat(procesado(avisar(compra("pro", "SUSCRIPCION_PRO", "paid")))).isTrue();
        revisarSalon("PRO", 310);
        assertThat(procesado(avisar(compra("pro", "SUSCRIPCION_PRO", "paid")))).isFalse();
        revisarSalon("PRO", 310);

        reset(pasarelaStripe);
        assertThat(pagar("suscripcion", camilo).getStatus()).isEqualTo(409);
        verify(pasarelaStripe, never()).crearSesion(any(), anyLong(), any());
        for (String nombre : List.of("mateo", "sara", "luis")) {
            assertThat(crearEstilista(nombre, nombre, String.valueOf(corte)).getStatus()).isEqualTo(201);
        }

        assertThat(procesado(avisar(compra("paquete", "PAQUETE_CREDITOS", "paid")))).isTrue();
        revisarSalon("PRO", 510);

        assertThat(procesado(avisar(cancelacion("sub_ajena_" + sufijo)))).isFalse();
        assertThat(procesado(avisar(cancelacion(suscripcion)))).isTrue();
        revisarSalon("GRATIS", 510);
        assertThat(procesado(avisar(cancelacion(suscripcion)))).isFalse();
    }

    @Test
    void sinUnaFirmaValidaRespondeYNoCambiaNada() throws Exception {
        String cuerpo = compra("pro", "SUSCRIPCION_PRO", "paid");

        assertThat(avisar(cuerpo, null).getStatus()).isEqualTo(400);
        assertThat(avisar(cuerpo, "cualquier-cosa").getStatus()).isEqualTo(400);
        assertThat(avisar(cuerpo, FirmaStripe.firmar(cuerpo, "otro-secreto")).getStatus()).isEqualTo(400);
        assertThat(avisar(cuerpo.replace("SUSCRIPCION_PRO", "PAQUETE_CREDITOS"),
                FirmaStripe.firmar(cuerpo, SECRETO)).getStatus()).isEqualTo(400);
        assertThat(avisar("no-es-json").getStatus()).isEqualTo(400);
        revisarSalon("GRATIS", 10);
    }

    @Test
    void losAvisosQueNoSonUnaCompraPagadaSeIgnoran() throws Exception {
        assertThat(procesado(avisar(compra("sin_pagar", "SUSCRIPCION_PRO", "unpaid")))).isFalse();
        assertThat(procesado(avisar(compra("otro_producto", "OTRA_COSA", "paid")))).isFalse();
        assertThat(procesado(avisar(evento("factura", "invoice.paid", "{\"object\":\"invoice\"}")))).isFalse();
        revisarSalon("GRATIS", 10);
    }

    @Test
    void elMismoAvisoRecibidoALaVezSumaUnaSolaVez() throws Exception {
        String cuerpo = compra("paquete", "PAQUETE_CREDITOS", "paid");

        List<Integer> codigos = aLaVez(4, i -> avisar(cuerpo));

        assertThat(codigos).containsOnly(200);
        revisarSalon("GRATIS", 210);
    }

    @Test
    void siFallaAlGuardarElEventoTampocoQuedaElCambioYStripePuedeReintentar() throws Exception {
        String cuerpo = compra("pro", "SUSCRIPCION_PRO", "paid");
        doThrow(new IllegalStateException("falla de prueba")).when(eventoStripeRepository).save(any());

        assertThat(avisar(cuerpo).getStatus()).isEqualTo(500);
        revisarSalon("GRATIS", 10);

        reset(eventoStripeRepository);
        assertThat(procesado(avisar(cuerpo))).isTrue();
        revisarSalon("PRO", 310);
    }

    @Test
    void unEstilistaNoPuedePagarYElResultadoEsPublico() throws Exception {
        crearEstilista("Mateo Gil", "mateo", String.valueOf(corte));

        assertThat(pagar("suscripcion", entrar("mateo")).getStatus()).isEqualTo(403);
        assertThat(pagar("creditos", null).getStatus()).isEqualTo(401);
        assertThat(leer(pedir("/api/pagos/resultado?estado=exito", null), 200).get("mensaje").asString())
                .contains("Pago recibido");
        assertThat(leer(pedir("/api/pagos/resultado?estado=cancelado", null), 200).get("mensaje").asString())
                .contains("cancelado");
        assertThat(pedir("/api/pagos/resultado?estado=otro", null).getStatus()).isEqualTo(400);
    }

    private JsonNode salon() throws Exception {
        return leer(pedir("/api/salon", camilo), 200);
    }

    private void revisarSalon(String plan, int creditos) throws Exception {
        JsonNode salon = salon();
        assertThat(salon.get("plan").asString()).isEqualTo(plan);
        assertThat(salon.get("creditosIa").asInt()).isEqualTo(creditos);
    }

    private MockHttpServletResponse pagar(String compra, String token) throws Exception {
        return enviar(post("/api/pagos/" + compra), token, "");
    }

    private MockHttpServletResponse avisar(String cuerpo) throws Exception {
        return avisar(cuerpo, FirmaStripe.firmar(cuerpo, SECRETO));
    }

    private MockHttpServletResponse avisar(String cuerpo, String firma) throws Exception {
        MockHttpServletRequestBuilder peticion = post("/api/pagos/webhook");
        if (firma != null) {
            peticion.header("Stripe-Signature", firma);
        }
        return enviar(peticion, null, cuerpo);
    }

    private boolean procesado(MockHttpServletResponse respuesta) throws Exception {
        JsonNode aviso = leer(respuesta, 200);
        assertThat(aviso.get("recibido").asBoolean()).isTrue();
        return aviso.get("procesado").asBoolean();
    }

    private String compra(String nombre, String tipo, String pago) {
        return evento(nombre, "checkout.session.completed", """
                {"id":"cs_1","object":"checkout.session","payment_status":"%s","subscription":"%s",
                "metadata":{"salonId":"%d","tipo":"%s"}}""".formatted(pago, suscripcion, salonId, tipo));
    }

    private String cancelacion(String suscripcionId) {
        return evento("cancela", "customer.subscription.deleted",
                "{\"id\":\"%s\",\"object\":\"subscription\",\"status\":\"canceled\"}".formatted(suscripcionId));
    }

    /** Con una versión de la API distinta a la de la librería, como puede pasar con una cuenta real. */
    private String evento(String nombre, String tipo, String objeto) {
        return """
                {"id":"evt_%s_%s","object":"event","api_version":"2026-09-30.endive","type":"%s",
                "data":{"object":%s}}""".formatted(nombre, sufijo, tipo, objeto);
    }
}
