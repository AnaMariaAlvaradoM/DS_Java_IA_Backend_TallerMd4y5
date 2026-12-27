package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import tools.jackson.databind.JsonNode;

/** Datos extremos o ambiguos: responden un error claro, nunca un 500 ni un dato distinto al que se envió. */
class DatosLimiteTest extends PruebaDeAgenda {

    private static final String FECHA_IMPOSIBLE = "+999999999-12-31";

    private long mateoId;

    @BeforeEach
    void crearEstilista() throws Exception {
        mateoId = id(crearEstilista("Mateo Gil", "mateo", String.valueOf(corte)), 201);
    }

    @Test
    void unaFechaImposibleResponde400() throws Exception {
        String slug = leer(pedir("/api/salon", camilo), 200).get("slug").asString();

        leer(pedir("/api/citas?fecha=" + FECHA_IMPOSIBLE, camilo), 400);
        leer(pedir("/api/publico/salones/" + slug + "/disponibilidad?servicioId=" + corte + "&estilistaId=" + mateoId
                + "&fecha=" + FECHA_IMPOSIBLE, null), 400);
        leer(agendar(corte, mateoId, FECHA_IMPOSIBLE + "T23:59:59", "3001112233"), 400);
    }

    @Test
    void unaHoraConZonaSeRechazaEnLugarDeCorrerLaCita() throws Exception {
        leer(agendar(corte, mateoId, dia + "T10:00:00Z", "3001112233"), 400);
        leer(agendar(corte, mateoId, dia + "T10:00:00-05:00", "3001112233"), 400);
        leer(agendar(corte, mateoId, dia + "T10:00:00", "3001112233"), 201);
        leer(agendar(corte, mateoId, dia + "T11:00", "3001112233"), 201);
    }

    @Test
    void elEstadoSeEscribeConSuNombre() throws Exception {
        long cita = id(agendar(corte, mateoId, dia + "T10:00:00", "3001112233"), 201);

        leer(enviar(patch("/api/citas/" + cita + "/estado"), camilo, "{\"estado\":3}"), 400);
        leer(cambiar(cita, camilo, "CANCELADA"), 200);
    }

    @Test
    void elErrorEsJsonAunqueSePidaOtroFormato() throws Exception {
        JsonNode error = leer(enviar(get("/api/citas?fecha=x").header(HttpHeaders.ACCEPT, "application/xml"),
                camilo, ""), 400);

        assertThat(error.size()).isEqualTo(4);
        assertThat(leer(enviar(get("/api/salon").header(HttpHeaders.ACCEPT, "application/xml"), camilo, ""), 406)
                .get("codigo").asInt()).isEqualTo(406);
    }
}
