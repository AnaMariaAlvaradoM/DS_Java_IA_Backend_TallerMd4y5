package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Recorre la agenda con MySQL. Guarda datos de verdad, porque dos peticiones simultáneas no pueden compartir
 * la misma transacción; al terminar borra solo los salones que creó.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AgendaTest {

    private final String sufijo = UUID.randomUUID().toString();
    private final List<Long> salonesCreados = new ArrayList<>();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private Clock reloj;

    private LocalDate dia;
    private String camilo;
    private long corte;
    private long barba;

    @BeforeEach
    void preparar() throws Exception {
        dia = LocalDate.now(reloj).plusDays(2);
        if (dia.getDayOfWeek() == DayOfWeek.SUNDAY) {
            dia = dia.plusDays(1);
        }
        camilo = registrar("Barbería La Navaja", "camilo");
        corte = id(enviar(post("/api/servicios"), camilo,
                "{\"nombre\":\"Corte clásico\",\"duracionMinutos\":45,\"precio\":35000}"), 201);
        barba = id(enviar(post("/api/servicios"), camilo,
                "{\"nombre\":\"Arreglo de barba\",\"duracionMinutos\":30,\"precio\":20000}"), 201);
    }

    @AfterEach
    void borrarSoloLoCreado() {
        for (Long salonId : salonesCreados) {
            jdbcTemplate.update("delete from citas where salon_id = ?", salonId);
            jdbcTemplate.update("delete from clientes where salon_id = ?", salonId);
            jdbcTemplate.update("delete from estilista_servicios where estilista_id in "
                    + "(select id from usuarios where salon_id = ?)", salonId);
            jdbcTemplate.update("delete from usuarios where salon_id = ?", salonId);
            jdbcTemplate.update("delete from servicios where salon_id = ?", salonId);
            jdbcTemplate.update("delete from salones where id = ?", salonId);
        }
    }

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

    private interface Peticion {
        MockHttpServletResponse enviar(int numero) throws Exception;
    }

    /** Lanza las peticiones al mismo tiempo, cada una en su hilo, y devuelve los códigos HTTP. */
    private static List<Integer> aLaVez(int cantidad, Peticion peticion) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(cantidad);
        try {
            CountDownLatch salida = new CountDownLatch(1);
            List<Future<Integer>> respuestas = new ArrayList<>();
            for (int i = 0; i < cantidad; i++) {
                int numero = i;
                Callable<Integer> tarea = () -> {
                    salida.await();
                    return peticion.enviar(numero).getStatus();
                };
                respuestas.add(hilos.submit(tarea));
            }
            salida.countDown();
            List<Integer> codigos = new ArrayList<>();
            for (Future<Integer> respuesta : respuestas) {
                codigos.add(respuesta.get());
            }
            return codigos;
        } finally {
            hilos.shutdownNow();
        }
    }

    private String registrar(String salon, String dueno) throws Exception {
        JsonNode sesion = leer(enviar(post("/api/auth/registro"), null, """
                {"salonNombre":"%s","ciudad":"Medellín","direccion":"Calle 10 # 43-20","telefono":"604 555 1234",
                "nombre":"%s","email":"%s","password":"secreta123"}
                """.formatted(salon, dueno, correo(dueno))), 201);
        salonesCreados.add(sesion.get("salonId").asLong());
        return sesion.get("token").asString();
    }

    private String entrar(String usuario) throws Exception {
        return leer(enviar(post("/api/auth/login"), null,
                "{\"email\":\"%s\",\"password\":\"secreta123\"}".formatted(correo(usuario))), 200)
                .get("token").asString();
    }

    private MockHttpServletResponse crearEstilista(String nombre, String usuario, String servicioIds)
            throws Exception {
        return enviar(post("/api/estilistas"), camilo,
                "{\"nombre\":\"%s\",\"email\":\"%s\",\"password\":\"secreta123\",\"servicioIds\":[%s]}"
                        .formatted(nombre, correo(usuario), servicioIds));
    }

    private MockHttpServletResponse agendar(long servicioId, long estilistaId, String inicio, String telefono)
            throws Exception {
        return enviar(post("/api/citas"), camilo, """
                {"clienteNombre":"Valentina Ruiz","clienteTelefono":"%s","servicioId":%d,"estilistaId":%d,
                "inicio":"%s"}
                """.formatted(telefono, servicioId, estilistaId, inicio));
    }

    private MockHttpServletResponse cambiar(long citaId, String token, String estado) throws Exception {
        return enviar(patch("/api/citas/" + citaId + "/estado"), token, "{\"estado\":\"" + estado + "\"}");
    }

    private MockHttpServletResponse pedir(String ruta, String token) throws Exception {
        return mockMvc.perform(get(ruta).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andReturn().getResponse();
    }

    private MockHttpServletResponse enviar(MockHttpServletRequestBuilder peticion, String token, String cuerpo)
            throws Exception {
        if (token != null) {
            peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mockMvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andReturn().getResponse();
    }

    private JsonNode leer(MockHttpServletResponse respuesta, int codigo) throws Exception {
        assertThat(respuesta.getStatus()).as(respuesta.getContentAsString()).isEqualTo(codigo);
        return objectMapper.readTree(respuesta.getContentAsString());
    }

    private long id(MockHttpServletResponse respuesta, int codigo) throws Exception {
        return leer(respuesta, codigo).get("id").asLong();
    }

    private String correo(String nombre) {
        return nombre + "." + sufijo + "@prueba.co";
    }
}
