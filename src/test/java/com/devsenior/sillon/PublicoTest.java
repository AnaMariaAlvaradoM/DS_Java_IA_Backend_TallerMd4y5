package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import tools.jackson.databind.JsonNode;

/** Lo que ve y hace un cliente sin iniciar sesión. */
class PublicoTest extends PruebaDeAgenda {

    private String ruta;
    private long mateoId;
    private long saraId;

    @BeforeEach
    void crearEquipo() throws Exception {
        ruta = rutaPublica(camilo);
        mateoId = id(crearEstilista("Mateo Gil", "mateo", corte + "," + barba), 201);
        saraId = id(crearEstilista("Sara Mejía", "sara", String.valueOf(corte)), 201);
    }

    @Test
    void elCatalogoMuestraSoloLoActivoYNingunCorreo() throws Exception {
        MockHttpServletResponse respuesta = pedir(ruta, null);
        JsonNode salon = leer(respuesta, 200);
        assertThat(respuesta.getContentAsString()).doesNotContain("@").doesNotContain("password");
        assertThat(salon.size()).isEqualTo(8);
        assertThat(salon.get("horario").asString())
                .isEqualTo("Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.");
        assertThat(salon.get("servicios").size()).isEqualTo(2);
        assertThat(salon.get("estilistas").size()).isEqualTo(2);
        assertThat(salon.get("estilistas").get(0).get("servicioIds").size()).isEqualTo(2);

        enviar(put("/api/servicios/" + barba), camilo,
                "{\"nombre\":\"Arreglo de barba\",\"duracionMinutos\":30,\"precio\":20000,\"activo\":false}");
        JsonNode sinBarba = leer(pedir(ruta, null), 200);
        assertThat(sinBarba.get("servicios").size()).isEqualTo(1);
        assertThat(sinBarba.get("estilistas").get(0).get("servicioIds").size()).isEqualTo(1);
        assertThat(disponibilidad(ruta, barba, mateoId, dia).getStatus()).isEqualTo(404);
    }

    @Test
    void unSlugQueNoExisteResponde404() throws Exception {
        String otra = "/api/publico/salones/no-existe-" + dia;

        assertThat(pedir(otra, null).getStatus()).isEqualTo(404);
        assertThat(disponibilidad(otra, corte, mateoId, dia).getStatus()).isEqualTo(404);
        assertThat(reservar(otra, mateoId, "Valentina Ruiz", "10:00").getStatus()).isEqualTo(404);
    }

    @Test
    void laReservaNacePendienteOcupaLaHoraYElDuenoLaConfirma() throws Exception {
        assertThat(horasLibres(dia)).contains("09:30:00", "10:00:00", "10:30:00");

        JsonNode cita = leer(reservar(ruta, mateoId, "Valentina Ruiz", "10:00"), 201);

        assertThat(cita.get("estado").asString()).isEqualTo("PENDIENTE");
        assertThat(cita.get("origen").asString()).isEqualTo("EN_LINEA");
        assertThat(cita.get("fin").asString()).isEqualTo(dia + "T10:45:00");
        assertThat(cita.get("precio").asInt()).isEqualTo(35000);
        assertThat(horasLibres(dia)).contains("09:00:00", "11:00:00")
                .doesNotContain("09:30:00", "10:00:00", "10:30:00");
        assertThat(agendar(barba, mateoId, dia + "T10:30:00", "310 222 3344").getStatus()).isEqualTo(409);
        JsonNode confirmada = leer(cambiar(cita.get("id").asLong(), camilo, "CONFIRMADA"), 200);
        assertThat(confirmada.get("estado").asString()).isEqualTo("CONFIRMADA");
    }

    @Test
    void laReservaNoRevelaElNombreGuardadoConEseTelefono() throws Exception {
        leer(reservar(ruta, mateoId, "Valentina Ruiz", "10:00"), 201);

        MockHttpServletResponse otra = reservar(ruta, mateoId, "Curioso", "12:00");

        assertThat(leer(otra, 201).get("clienteNombre").asString()).isEqualTo("Curioso");
        assertThat(otra.getContentAsString()).doesNotContain("Valentina");
        JsonNode clientes = leer(pedir("/api/clientes", camilo), 200);
        assertThat(clientes.size()).isEqualTo(1);
        assertThat(clientes.get(0).get("nombre").asString()).isEqualTo("Valentina Ruiz");
    }

    @Test
    void laDisponibilidadValidaSusDatos() throws Exception {
        assertThat(disponibilidad(ruta, barba, saraId, dia).getStatus()).isEqualTo(409);
        assertThat(pedir(ruta + "/disponibilidad?servicioId=" + corte, null).getStatus()).isEqualTo(400);
        assertThat(horasLibres(dia.minusDays(30))).isEmpty();
        assertThat(horasLibres(dia.with(TemporalAdjusters.next(DayOfWeek.SUNDAY)))).isEmpty();
    }

    @Test
    void noSeReservaEnUnSalonConElEstilistaDeOtro() throws Exception {
        String aurora = rutaPublica(registrar("Salón Aurora", "diana"));

        assertThat(reservar(aurora, mateoId, "Valentina Ruiz", "10:00").getStatus()).isEqualTo(404);
        assertThat(disponibilidad(aurora, corte, mateoId, dia).getStatus()).isEqualTo(404);
    }

    @Test
    void siElClienteYElSalonPidenLaMismaHoraALaVezSoloUnoLaObtiene() throws Exception {
        List<Integer> codigos = aLaVez(4, i -> i % 2 == 0
                ? reservar(ruta, mateoId, "Valentina Ruiz", "10:00")
                : agendar(corte, mateoId, dia + "T10:00:00", "310 222 3344"));

        assertThat(codigos).containsExactlyInAnyOrder(201, 409, 409, 409);
    }

    private String rutaPublica(String token) throws Exception {
        return "/api/publico/salones/" + leer(pedir("/api/salon", token), 200).get("slug").asString();
    }

    private MockHttpServletResponse disponibilidad(String ruta, long servicioId, long estilistaId, LocalDate fecha)
            throws Exception {
        return pedir(ruta + "/disponibilidad?servicioId=" + servicioId + "&estilistaId=" + estilistaId + "&fecha="
                + fecha, null);
    }

    private List<String> horasLibres(LocalDate fecha) throws Exception {
        return leer(disponibilidad(ruta, corte, mateoId, fecha), 200).get("horariosLibres").valueStream()
                .map(JsonNode::asString)
                .toList();
    }

    private MockHttpServletResponse reservar(String ruta, long estilistaId, String nombre, String hora)
            throws Exception {
        return enviar(post(ruta + "/reservas"), null, """
                {"clienteNombre":"%s","clienteTelefono":"300 111 2233","servicioId":%d,"estilistaId":%d,
                "inicio":"%sT%s:00"}
                """.formatted(nombre, corte, estilistaId, dia, hora));
    }
}
