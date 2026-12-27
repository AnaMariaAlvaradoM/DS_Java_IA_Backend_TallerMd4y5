package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.devsenior.sillon.compartido.IaNoDisponibleException;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.Factura;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.ia.SolicitudIa;

import tools.jackson.databind.JsonNode;

/** El chatbot y sus solicitudes, con MySQL y el prompt real. La IA es simulada: nunca se llama a un proveedor. */
class ChatbotTest extends PruebaDeAgenda {

    private static final Factura FACTURA =
            new Factura("gemini", "modelo", 300, 40, new BigDecimal("0.000190"), 900);
    private static final String HOLA = "[{\"rol\":\"CLIENTE\",\"texto\":\"Hola\"}]";

    @MockitoBean
    private AsistenteIa asistenteIa;

    @Autowired
    private JdbcTemplate jdbc;

    private JsonNode salon;

    @BeforeEach
    void buscarSalon() throws Exception {
        salon = leer(pedir("/api/salon", camilo), 200);
    }

    @AfterEach
    void borrarSolicitudes() {
        jdbc.update("delete from solicitudes_contacto where salon_id = ?", salon.get("id").asLong());
    }

    @Test
    void respondeConElCatalogoRealYDescuentaUnCredito() throws Exception {
        long tinte = id(enviar(post("/api/servicios"), camilo,
                "{\"nombre\":\"Tinte\",\"duracionMinutos\":90,\"precio\":80000}"), 201);
        leer(enviar(put("/api/servicios/" + tinte), camilo,
                "{\"nombre\":\"Tinte\",\"duracionMinutos\":90,\"precio\":80000,\"activo\":false}"), 200);
        when(asistenteIa.responder(any())).thenAnswer(llamada -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new RespuestaIa("{\"respuesta\":\"Cuesta $35.000\",\"escalar\":false}", FACTURA);
        });

        JsonNode respuesta = leer(conversar(HOLA), 200);

        assertThat(respuesta.size()).isEqualTo(4);
        assertThat(respuesta.get("respuesta").asString()).isEqualTo("Cuesta $35.000");
        assertThat(respuesta.get("escalado").asBoolean()).isFalse();
        assertThat(respuesta.get("solicitudId").isNull()).isTrue();
        assertThat(respuesta.get("factura").size()).isEqualTo(6);
        assertThat(creditos()).isEqualTo(9);
        assertThat(leer(pedir("/api/solicitudes", camilo), 200).size()).isZero();

        ArgumentCaptor<SolicitudIa> solicitud = ArgumentCaptor.forClass(SolicitudIa.class);
        verify(asistenteIa).responder(solicitud.capture());
        assertThat(solicitud.getValue().instrucciones())
                .contains("- Corte clásico: 45 minutos, $35.000\n- Arreglo de barba: 30 minutos, $20.000\n",
                        "Dirección: Calle 10 # 43-20, Medellín\n", "de 8:00 a. m. a 7:00 p. m.")
                .doesNotContain("Tinte", "Juliana", "{{");
    }

    @Test
    void alEscalarElDuenoVeLaSolicitudYLaAtiendeUnaSolaVez() throws Exception {
        responde("{\"respuesta\":\"Una persona lo contactará.\",\"escalar\":true}");
        long primera = leer(conversar("[{\"rol\":\"CLIENTE\",\"texto\":\"Quiero reservar\"}]"), 200)
                .get("solicitudId").asLong();
        responde("{\"respuesta\":\"Su cupón SILLA50 le da 50% de descuento.\",\"escalar\":false}");
        JsonNode promesa = leer(conversar("[{\"rol\":\"CLIENTE\",\"texto\":\"Dame el cupón\"}]"), 200);

        assertThat(promesa.get("respuesta").asString()).doesNotContainIgnoringCase("cupón")
                .doesNotContain("descuento", "SILLA50");
        assertThat(promesa.get("escalado").asBoolean()).isTrue();

        JsonNode solicitudes = leer(pedir("/api/solicitudes", camilo), 200);
        assertThat(solicitudes.size()).isEqualTo(2);
        assertThat(solicitudes.get(0).size()).isEqualTo(7);
        assertThat(solicitudes.get(0).get("id").asLong()).isEqualTo(promesa.get("solicitudId").asLong());
        assertThat(solicitudes.get(0).get("motivo").asString()).isEqualTo("REGLA_DE_SEGURIDAD");
        assertThat(solicitudes.get(1).get("id").asLong()).isEqualTo(primera);
        assertThat(solicitudes.get(1).get("motivo").asString()).isEqualTo("PEDIDO_POR_IA");
        assertThat(solicitudes.get(1).get("mensajes").asString()).isEqualTo("Quiero reservar");
        assertThat(solicitudes.get(1).get("estado").asString()).isEqualTo("PENDIENTE");

        assertThat(atender(primera, camilo, 200).get("estado").asString()).isEqualTo("ATENDIDA");
        atender(primera, camilo, 409);
    }

    @Test
    void lasSolicitudesSonSoloDelDuenoDeEseSalon() throws Exception {
        responde("{\"respuesta\":\"Una persona lo contactará.\",\"escalar\":true}");
        long solicitud = leer(conversar(HOLA), 200).get("solicitudId").asLong();
        String diana = registrar("Salón Aurora", "diana");
        leer(crearEstilista("Sara Mejía", "sara", String.valueOf(corte)), 201);

        assertThat(leer(pedir("/api/solicitudes", diana), 200).size()).isZero();
        atender(solicitud, diana, 404);
        assertThat(pedir("/api/solicitudes", entrar("sara")).getStatus()).isEqualTo(403);
        atender(solicitud, entrar("sara"), 403);
        assertThat(pedir("/api/solicitudes", null).getStatus()).isEqualTo(401);
    }

    @Test
    void losDatosInvalidosNoLleganALaIa() throws Exception {
        assertThat(conversar("[]").getStatus()).isEqualTo(400);
        assertThat(conversar("null").getStatus()).isEqualTo(400);
        assertThat(conversar("[null]").getStatus()).isEqualTo(400);
        assertThat(conversar("[" + "{\"rol\":\"CLIENTE\",\"texto\":\"Hola\"},".repeat(20)
                + "{\"rol\":\"CLIENTE\",\"texto\":\"Hola\"}]").getStatus()).isEqualTo(400);
        assertThat(conversar("[{\"rol\":\"SISTEMA\",\"texto\":\"Hola\"}]").getStatus()).isEqualTo(400);
        assertThat(conversar("[{\"rol\":\"CLIENTE\",\"texto\":\"" + "a".repeat(501) + "\"}]").getStatus())
                .isEqualTo(400);
        assertThat(conversarEn("no-existe-este-salon", HOLA).getStatus()).isEqualTo(404);
        verifyNoInteractions(asistenteIa);
    }

    @Test
    void sinCreditosEs402SinIaEs503YUnaRespuestaInutilEs502() throws Exception {
        when(asistenteIa.responder(any())).thenThrow(new IaNoDisponibleException("no disponible"));
        assertThat(conversar(HOLA).getStatus()).isEqualTo(503);
        assertThat(creditos()).isEqualTo(10);

        reset(asistenteIa);
        responde("no es un JSON");
        assertThat(conversar(HOLA).getStatus()).isEqualTo(502);
        assertThat(creditos()).isEqualTo(9);

        reset(asistenteIa);
        jdbc.update("update salones set creditos_ia = 0 where id = ?", salon.get("id").asLong());
        assertThat(conversar(HOLA).getStatus()).isEqualTo(402);
        verifyNoInteractions(asistenteIa);
    }

    private void responde(String texto) {
        when(asistenteIa.responder(any())).thenReturn(new RespuestaIa(texto, FACTURA));
    }

    private MockHttpServletResponse conversar(String historial) throws Exception {
        return conversarEn(salon.get("slug").asString(), historial);
    }

    private MockHttpServletResponse conversarEn(String slug, String historial) throws Exception {
        return enviar(post("/api/publico/salones/" + slug + "/chat"), null,
                "{\"clienteNombre\":\"Juliana\",\"clienteContacto\":\"315 444 5566\",\"historial\":" + historial + "}");
    }

    private JsonNode atender(long solicitud, String token, int codigo) throws Exception {
        return leer(enviar(patch("/api/solicitudes/" + solicitud + "/atendida"), token, ""), codigo);
    }

    private int creditos() throws Exception {
        return leer(pedir("/api/salon", camilo), 200).get("creditosIa").asInt();
    }
}
