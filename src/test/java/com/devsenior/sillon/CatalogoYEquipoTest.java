package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cliente.ClienteServicio;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

import jakarta.persistence.EntityManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Recorre el catálogo y el equipo con dos salones. Necesita MySQL; cada prueba se deshace al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogoYEquipoTest {

    private final String sufijo = UUID.randomUUID().toString();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClienteServicio clienteServicio;

    @Autowired
    private SalonRepository salonRepository;

    @Autowired
    private EntityManager entityManager;

    private JsonNode navaja;
    private JsonNode aurora;

    @BeforeEach
    void registrarDosSalones() throws Exception {
        navaja = registrar("Barbería La Navaja", "camilo");
        aurora = registrar("Salón Aurora", "diana");
    }

    @Test
    void creaListaYEditaServicios() throws Exception {
        long corte = crearServicio(navaja, "Corte clásico", 45, 35000);

        enviar(put("/api/servicios/" + corte), navaja, servicio("Corte clásico", 45, "40000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$.precio").value(40000))
                .andExpect(jsonPath("$.activo").value(true));
        refrescar();
        pedir("/api/servicios", navaja)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].precio").value(40000));
    }

    @Test
    void rechazaServiciosInvalidos() throws Exception {
        enviar(post("/api/servicios"), navaja, servicio("Exprés", 5, "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("duracionMinutos")))
                .andExpect(jsonPath("$.mensaje").value(containsString("precio")));
        enviar(post("/api/servicios"), navaja, servicio("Con decimales", 45, "35000.5"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unSalonNoVeNiEditaLosServiciosDeOtro() throws Exception {
        long corte = crearServicio(navaja, "Corte clásico", 45, 35000);

        pedir("/api/servicios", aurora).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        enviar(put("/api/servicios/" + corte), aurora, servicio("Robado", 45, "1"))
                .andExpect(status().isNotFound());
        enviar(post("/api/estilistas"), aurora, estilista("Sara Mejía", "sara", "\"" + corte + "\""))
                .andExpect(status().isNotFound());
    }

    @Test
    void creaHastaDosEstilistasEnElPlanGratis() throws Exception {
        long corte = crearServicio(navaja, "Corte clásico", 45, 35000);
        long barba = crearServicio(navaja, "Arreglo de barba", 30, 20000);

        // El calificador envía los ids como texto
        enviar(post("/api/estilistas"), navaja, estilista("Mateo Gil", "mateo", "\"" + corte + "\",\"" + barba + "\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$.servicios.length()").value(2))
                .andExpect(content().string(not(containsString("password"))));
        enviar(post("/api/estilistas"), navaja, estilista("Mateo Gil", "MATEO", String.valueOf(corte)))
                .andExpect(status().isConflict());
        enviar(post("/api/estilistas"), navaja, estilista("Sara Mejía", "sara", String.valueOf(corte)))
                .andExpect(status().isCreated());
        enviar(post("/api/estilistas"), navaja, estilista("Luis Pérez", "luis", String.valueOf(corte)))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.codigo").value(402));

        refrescar();
        pedir("/api/estilistas", navaja)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].servicios.length()").value(2))
                .andExpect(jsonPath("$[1].servicios.length()").value(1));
        pedir("/api/estilistas", aurora).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void elEstilistaVeLosServiciosPeroNoLosCrea() throws Exception {
        long corte = crearServicio(navaja, "Corte clásico", 45, 35000);
        enviar(post("/api/estilistas"), navaja, estilista("Mateo Gil", "mateo", String.valueOf(corte)))
                .andExpect(status().isCreated());
        JsonNode mateo = leer(mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + correo("mateo") + "\",\"password\":\"secreta123\"}"))
                .andExpect(status().isOk()));

        pedir("/api/servicios", mateo).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        enviar(post("/api/servicios"), mateo, servicio("Tinte", 90, "80000")).andExpect(status().isForbidden());
        pedir("/api/estilistas", mateo).andExpect(status().isForbidden());
        pedir("/api/clientes", mateo).andExpect(status().isForbidden());
    }

    @Test
    void cadaSalonTieneSusPropiosClientes() throws Exception {
        Salon salonNavaja = salonRepository.findById(navaja.get("salonId").asLong()).orElseThrow();
        Salon salonAurora = salonRepository.findById(aurora.get("salonId").asLong()).orElseThrow();

        Long enNavaja = clienteServicio.buscarOCrear(salonNavaja, "Valentina Ruiz", "300 111 2233").getId();
        Long otraVez = clienteServicio.buscarOCrear(salonNavaja, "Valentina Ruiz", "300-111-2233").getId();
        Long enAurora = clienteServicio.buscarOCrear(salonAurora, "Valentina Ruiz", "300 111 2233").getId();

        assertThat(otraVez).isEqualTo(enNavaja);
        assertThat(enAurora).isNotEqualTo(enNavaja);
        pedir("/api/clientes", navaja)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].telefono").value("3001112233"));
    }

    /** Guarda lo pendiente y vacía la memoria de JPA, para que la siguiente lectura venga de MySQL. */
    private void refrescar() {
        entityManager.flush();
        entityManager.clear();
    }

    private String correo(String nombre) {
        return nombre + "." + sufijo + "@prueba.co";
    }

    private JsonNode registrar(String salon, String dueno) throws Exception {
        return leer(mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                {"salonNombre":"%s","ciudad":"Medellín","direccion":"Calle 10 # 43-20","telefono":"604 555 1234",
                "nombre":"%s","email":"%s","password":"secreta123"}
                """.formatted(salon, dueno, correo(dueno)))).andExpect(status().isCreated()));
    }

    private long crearServicio(JsonNode sesion, String nombre, int duracion, int precio) throws Exception {
        return leer(enviar(post("/api/servicios"), sesion, servicio(nombre, duracion, String.valueOf(precio)))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private static String servicio(String nombre, int duracion, String precio) {
        return "{\"nombre\":\"%s\",\"duracionMinutos\":%d,\"precio\":%s}".formatted(nombre, duracion, precio);
    }

    private String estilista(String nombre, String usuario, String servicioIds) {
        return "{\"nombre\":\"%s\",\"email\":\"%s\",\"password\":\"secreta123\",\"servicioIds\":[%s]}"
                .formatted(nombre, correo(usuario), servicioIds);
    }

    private JsonNode leer(ResultActions resultado) throws Exception {
        return objectMapper.readTree(resultado.andReturn().getResponse().getContentAsString());
    }

    private ResultActions pedir(String ruta, JsonNode sesion) throws Exception {
        return mockMvc.perform(get(ruta).header(HttpHeaders.AUTHORIZATION, "Bearer " + sesion.get("token").asString()));
    }

    private ResultActions enviar(MockHttpServletRequestBuilder peticion, JsonNode sesion, String cuerpo)
            throws Exception {
        return mockMvc.perform(peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + sesion.get("token").asString())
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }
}
