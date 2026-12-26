package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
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
 * Base de las pruebas que recorren la agenda con MySQL. Registra una barbería con dos servicios. Guarda datos de verdad, porque dos peticiones simultáneas no pueden compartir
 * la misma transacción; al terminar borra solo los salones que creó.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class PruebaDeAgenda {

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

    protected LocalDate dia;
    protected String camilo;
    protected long corte;
    protected long barba;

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

    protected interface Peticion {
        MockHttpServletResponse enviar(int numero) throws Exception;
    }

    /** Lanza las peticiones al mismo tiempo, cada una en su hilo, y devuelve los códigos HTTP. */
    protected static List<Integer> aLaVez(int cantidad, Peticion peticion) throws Exception {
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

    protected String registrar(String salon, String dueno) throws Exception {
        JsonNode sesion = leer(enviar(post("/api/auth/registro"), null, """
                {"salonNombre":"%s","ciudad":"Medellín","direccion":"Calle 10 # 43-20","telefono":"604 555 1234",
                "nombre":"%s","email":"%s","password":"secreta123"}
                """.formatted(salon, dueno, correo(dueno))), 201);
        salonesCreados.add(sesion.get("salonId").asLong());
        return sesion.get("token").asString();
    }

    protected String entrar(String usuario) throws Exception {
        return leer(enviar(post("/api/auth/login"), null,
                "{\"email\":\"%s\",\"password\":\"secreta123\"}".formatted(correo(usuario))), 200)
                .get("token").asString();
    }

    protected MockHttpServletResponse crearEstilista(String nombre, String usuario, String servicioIds)
            throws Exception {
        return enviar(post("/api/estilistas"), camilo,
                "{\"nombre\":\"%s\",\"email\":\"%s\",\"password\":\"secreta123\",\"servicioIds\":[%s]}"
                        .formatted(nombre, correo(usuario), servicioIds));
    }

    protected MockHttpServletResponse agendar(long servicioId, long estilistaId, String inicio, String telefono)
            throws Exception {
        return enviar(post("/api/citas"), camilo, """
                {"clienteNombre":"Valentina Ruiz","clienteTelefono":"%s","servicioId":%d,"estilistaId":%d,
                "inicio":"%s"}
                """.formatted(telefono, servicioId, estilistaId, inicio));
    }

    protected MockHttpServletResponse cambiar(long citaId, String token, String estado) throws Exception {
        return enviar(patch("/api/citas/" + citaId + "/estado"), token, "{\"estado\":\"" + estado + "\"}");
    }

    protected MockHttpServletResponse pedir(String ruta, String token) throws Exception {
        MockHttpServletRequestBuilder peticion = get(ruta);
        if (token != null) {
            peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mockMvc.perform(peticion).andReturn().getResponse();
    }

    protected MockHttpServletResponse enviar(MockHttpServletRequestBuilder peticion, String token, String cuerpo)
            throws Exception {
        if (token != null) {
            peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mockMvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andReturn().getResponse();
    }

    protected JsonNode leer(MockHttpServletResponse respuesta, int codigo) throws Exception {
        assertThat(respuesta.getStatus()).as(respuesta.getContentAsString()).isEqualTo(codigo);
        return objectMapper.readTree(respuesta.getContentAsString());
    }

    protected long id(MockHttpServletResponse respuesta, int codigo) throws Exception {
        return leer(respuesta, codigo).get("id").asLong();
    }

    protected String correo(String nombre) {
        return nombre + "." + sufijo + "@prueba.co";
    }
}
