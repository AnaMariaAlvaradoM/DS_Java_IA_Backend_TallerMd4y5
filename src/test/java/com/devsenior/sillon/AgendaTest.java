package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import tools.jackson.databind.JsonNode;

/** La agenda vista por el dueño y sus estilistas. */
class AgendaTest extends PruebaDeAgenda {

    @Test
    void agendaListaYCambiaEstados() throws Exception {
        long mateoId = id(crearEstilista("Mateo Gil", "mateo", corte + "," + barba), 201);
        long saraId = id(crearEstilista("Sara Mejía", "sara", String.valueOf(corte)), 201);

        JsonNode citaMateo = leer(agendar(corte, mateoId, dia + "T10:00:00", "300 111 2233"), 201);
        assertThat(citaMateo.size()).isEqualTo(15);
        assertThat(citaMateo.get("estado").asString()).isEqualTo("CONFIRMADA");
        assertThat(citaMateo.get("origen").asString()).isEqualTo("SALON");
        assertThat(citaMateo.get("fin").asString()).isEqualTo(dia + "T10:45:00");
        assertThat(citaMateo.get("precio").asInt()).isEqualTo(35000);

        assertThat(agendar(barba, mateoId, dia + "T10:30:00", "310 222 3344").getStatus()).isEqualTo(409);
        assertThat(agendar(barba, mateoId, dia + "T10:45:00", "300-111-2233").getStatus()).isEqualTo(201);
        long citaSara = id(agendar(corte, saraId, dia + "T10:30:00", "310 222 3344"), 201);

        assertThat(agendar(barba, saraId, dia + "T15:00:00", "310 222 3344").getStatus()).isEqualTo(409);
        assertThat(agendar(corte, mateoId, dia + "T18:45:00", "310 222 3344").getStatus()).isEqualTo(409);
        assertThat(agendar(corte, mateoId, "2025-01-15T10:00:00", "310 222 3344").getStatus()).isEqualTo(409);
        LocalDate domingo = dia.with(TemporalAdjusters.next(DayOfWeek.SUNDAY));
        assertThat(agendar(corte, mateoId, domingo + "T10:00:00", "310 222 3344").getStatus()).isEqualTo(409);
        MockHttpServletResponse sinDigitos = agendar(corte, mateoId, dia + "T15:00:00", "abcdefg");
        assertThat(sinDigitos.getStatus()).isEqualTo(400);
        assertThat(sinDigitos.getContentAsString()).contains("clienteTelefono");

        assertThat(leer(pedir("/api/citas?fecha=" + dia, camilo), 200).size()).isEqualTo(3);
        assertThat(leer(pedir("/api/clientes", camilo), 200).size()).isEqualTo(2);
        assertThat(pedir("/api/citas?fecha=manana", camilo).getStatus()).isEqualTo(400);

        String mateo = entrar("mateo");
        JsonNode citasDeMateo = leer(pedir("/api/citas?fecha=" + dia, mateo), 200);
        assertThat(citasDeMateo.size()).isEqualTo(2);
        assertThat(citasDeMateo.get(0).get("estilistaNombre").asString()).isEqualTo("Mateo Gil");
        long citaMateoId = citaMateo.get("id").asLong();
        assertThat(cambiar(citaSara, mateo, "COMPLETADA").getStatus()).isEqualTo(404);
        assertThat(cambiar(citaMateoId, mateo, "CANCELADA").getStatus()).isEqualTo(403);
        assertThat(cambiar(citaMateoId, camilo, "PENDIENTE").getStatus()).isEqualTo(409);
        assertThat(cambiar(citaMateoId, camilo, "OTRO").getStatus()).isEqualTo(400);
        JsonNode completada = leer(cambiar(citaMateoId, mateo, "COMPLETADA"), 200);
        assertThat(completada.get("fechaActualizacion").asString())
                .isGreaterThan(completada.get("fechaCreacion").asString());

        // Una cita cancelada libera su hora
        assertThat(cambiar(citaSara, camilo, "CANCELADA").getStatus()).isEqualTo(200);
        assertThat(agendar(corte, saraId, dia + "T10:30:00", "310 222 3344").getStatus()).isEqualTo(201);

        // Otro salón no ve ni toca nada de esto
        String diana = registrar("Salón Aurora", "diana");
        assertThat(leer(pedir("/api/citas?fecha=" + dia, diana), 200).size()).isZero();
        assertThat(cambiar(citaSara, diana, "COMPLETADA").getStatus()).isEqualTo(404);
    }

    @Test
    void siDosPersonasPidenLaMismaHoraALaVezSoloUnaQuedaAgendada() throws Exception {
        long mateoId = id(crearEstilista("Mateo Gil", "mateo", String.valueOf(corte)), 201);

        List<Integer> codigos = aLaVez(4, i -> agendar(corte, mateoId, dia + "T10:00:00", "300 111 223" + i));

        assertThat(codigos).containsExactlyInAnyOrder(201, 409, 409, 409);
        assertThat(leer(pedir("/api/citas?fecha=" + dia, camilo), 200).size()).isEqualTo(1);
    }

    @Test
    void variosEstilistasCreadosALaVezNoPasanElLimiteDelPlan() throws Exception {
        List<Integer> codigos = aLaVez(4, i -> crearEstilista("Estilista " + i, "e" + i, String.valueOf(corte)));

        assertThat(codigos).containsExactlyInAnyOrder(201, 201, 402, 402);
    }
}
