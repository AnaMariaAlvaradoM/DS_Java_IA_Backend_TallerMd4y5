package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.math.BigDecimal;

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

/** El recordatorio completo, con MySQL y el prompt real. La IA es simulada: nunca se llama a un proveedor. */
class RecordatorioTest extends PruebaDeAgenda {

    private static final Factura FACTURA =
            new Factura("gemini", "modelo", 300, 80, new BigDecimal("0.000290"), 900);

    @MockitoBean
    private AsistenteIa asistenteIa;

    @Autowired
    private JdbcTemplate jdbc;

    private long citaId;

    @BeforeEach
    void agendarConSara() throws Exception {
        long saraId = id(crearEstilista("Sara Mejía", "sara", String.valueOf(corte)), 201);
        citaId = id(agendar(corte, saraId, dia + "T10:30:00", "310 222 3344"), 201);
    }

    @Test
    void entregaElBorradorConLaFacturaYDescuentaUnCredito() throws Exception {
        when(asistenteIa.responder(any())).thenAnswer(llamada -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new RespuestaIa("{\"mensaje\":\"Hola, Valentina. La esperamos.\"}", FACTURA);
        });

        JsonNode recordatorio = leer(recordar(citaId, camilo), 200);

        assertThat(recordatorio.size()).isEqualTo(5);
        assertThat(recordatorio.get("citaId").asLong()).isEqualTo(citaId);
        assertThat(recordatorio.get("telefonoCliente").asString()).isEqualTo("3102223344");
        assertThat(recordatorio.get("mensaje").asString()).isEqualTo("Hola, Valentina. La esperamos.");
        assertThat(recordatorio.get("creditosRestantes").asInt()).isEqualTo(9);
        assertThat(recordatorio.get("factura").get("proveedor").asString()).isEqualTo("gemini");
        assertThat(recordatorio.get("factura").get("tokensEntrada").asInt()).isEqualTo(300);
        assertThat(recordatorio.get("factura").size()).isEqualTo(6);
    }

    @Test
    void laIaRecibeLosDatosEnLasInstruccionesYElNombreAparte() throws Exception {
        responde("{\"mensaje\":\"Hola\"}");

        leer(recordar(citaId, camilo), 200);

        ArgumentCaptor<SolicitudIa> solicitud = ArgumentCaptor.forClass(SolicitudIa.class);
        verify(asistenteIa).responder(solicitud.capture());
        assertThat(solicitud.getValue().instrucciones())
                .contains("para Barbería La Navaja.", "\nServicio: Corte clásico (45 minutos)\n",
                        "\nEstilista: Sara Mejía\n", "\nHora: 10:30 a. m.\n", "\nValor: $35.000\n",
                        "\nDirección: Calle 10 # 43-20, Medellín\n", "\"mensaje\"")
                .doesNotContain("Valentina", "{{");
        assertThat(solicitud.getValue().mensajes()).singleElement()
                .satisfies(mensaje -> assertThat(mensaje.texto()).contains("Valentina Ruiz"));
    }

    @Test
    void unaCitaTerminadaResponde409YNoGastaCreditos() throws Exception {
        cambiar(citaId, camilo, "CANCELADA");

        assertThat(recordar(citaId, camilo).getStatus()).isEqualTo(409);
        assertThat(creditos()).isEqualTo(10);
        verifyNoInteractions(asistenteIa);
    }

    @Test
    void sinCreditosResponde402SinLlamarALaIa() throws Exception {
        jdbc.update("update salones set creditos_ia = 0 where id = ?", salonId());

        assertThat(recordar(citaId, camilo).getStatus()).isEqualTo(402);
        verifyNoInteractions(asistenteIa);
    }

    @Test
    void siLaIaNoRespondeEs503YNoSeCobraPeroSiRespondeMalEs502YSeCobra() throws Exception {
        when(asistenteIa.responder(any())).thenThrow(new IaNoDisponibleException("no disponible"));
        assertThat(recordar(citaId, camilo).getStatus()).isEqualTo(503);
        assertThat(creditos()).isEqualTo(10);

        reset(asistenteIa);
        responde("{\"mensaje\":\"\"}");
        assertThat(recordar(citaId, camilo).getStatus()).isEqualTo(502);
        assertThat(creditos()).isEqualTo(9);

        responde("{\"mensaje\":\"" + "a".repeat(701) + "\"}");
        assertThat(recordar(citaId, camilo).getStatus()).isEqualTo(502);
        assertThat(creditos()).isEqualTo(8);
    }

    @Test
    void soloElDuenoDeEseSalonPuedePedirlo() throws Exception {
        assertThat(recordar(citaId, entrar("sara")).getStatus()).isEqualTo(403);
        assertThat(recordar(citaId, null).getStatus()).isEqualTo(401);
        assertThat(recordar(citaId, registrar("Salón Aurora", "diana")).getStatus()).isEqualTo(404);
        verifyNoInteractions(asistenteIa);
    }

    private void responde(String texto) {
        when(asistenteIa.responder(any())).thenReturn(new RespuestaIa(texto, FACTURA));
    }

    private MockHttpServletResponse recordar(long cita, String token) throws Exception {
        return enviar(post("/api/citas/" + cita + "/recordatorio"), token, "");
    }

    private long salonId() throws Exception {
        return leer(pedir("/api/salon", camilo), 200).get("id").asLong();
    }

    private int creditos() throws Exception {
        return leer(pedir("/api/salon", camilo), 200).get("creditosIa").asInt();
    }
}
