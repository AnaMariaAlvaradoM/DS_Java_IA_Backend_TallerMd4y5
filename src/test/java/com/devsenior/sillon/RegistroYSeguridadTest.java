package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Recorre las rutas reales. Necesita MySQL encendido; cada prueba se deshace al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegistroYSeguridadTest {

    private final String email = "camilo." + UUID.randomUUID() + "@navaja.co";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void registroLoginVerElSalonYCambiarElHorario() throws Exception {
        JsonNode registro = registrar();
        assertThat(registro.get("rol").asString()).isEqualTo("DUENO");
        assertThat(registro.get("salonSlug").asString()).startsWith("barberia-la-navaja");

        String login = enviar("/api/auth/login",
                "{\"email\":\" " + email.toUpperCase() + "\",\"password\":\"secreta123\"}")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(login).get("token").asString();

        mockMvc.perform(get("/api/salon").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$.id").value(registro.get("salonId").asLong()))
                .andExpect(jsonPath("$.nombre").value("Barbería La Navaja"))
                .andExpect(jsonPath("$.plan").value("GRATIS"))
                .andExpect(jsonPath("$.creditosIa").value(10))
                .andExpect(jsonPath("$.configuracion.horaApertura").value("08:00:00"));

        configurar(token, "{\"horaApertura\":\"09:00\",\"horaCierre\":\"20:00\",\"abreDomingos\":true,"
                + "\"intervaloMinutos\":45}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configuracion.horaCierre").value("20:00:00"))
                .andExpect(jsonPath("$.configuracion.intervaloMinutos").value(45));
        configurar(token, "{\"horaApertura\":\"19:00\",\"horaCierre\":\"08:00\",\"abreDomingos\":false,"
                + "\"intervaloMinutos\":30}")
                .andExpect(status().isConflict());
        configurar(token, "{\"horaApertura\":\"09:00\",\"intervaloMinutos\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("horaCierre")))
                .andExpect(jsonPath("$.mensaje").value(containsString("abreDomingos")))
                .andExpect(jsonPath("$.mensaje").value(containsString("intervaloMinutos")));
    }

    @Test
    void elRegistroRechazaCorreosRepetidosYDatosInvalidos() throws Exception {
        registrar();

        enviar("/api/auth/registro", cuerpoRegistro(email.toUpperCase(), "secreta123"))
                .andExpect(status().isConflict());
        enviar("/api/auth/registro", cuerpoRegistro("sin-arroba", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("email")))
                .andExpect(jsonPath("$.mensaje").value(containsString("password")));
    }

    @Test
    void unaPasswordIncorrectaResponde401() throws Exception {
        registrar();

        enviar("/api/auth/login", "{\"email\":\"" + email + "\",\"password\":\"incorrecta\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));
    }

    @Test
    void sinTokenOConUnTokenInvalidoResponde401ConElFormatoUnico() throws Exception {
        mockMvc.perform(get("/api/salon"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.codigo").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").isNotEmpty())
                .andExpect(jsonPath("$.fecha").isNotEmpty());
        pedir("/api/salon", "no-es-un-token").andExpect(status().isUnauthorized());
    }

    @Test
    void elRolEquivocadoResponde403ConElFormatoUnico() throws Exception {
        String token = registrar().get("token").asString();

        pedir("/api/admin/salones", token)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.codigo").value(403));

        usuario().setRol(Rol.ESTILISTA);
        usuarioRepository.flush();
        pedir("/api/salon", token).andExpect(status().isForbidden());
    }

    @Test
    void elTokenDeUnUsuarioInactivoDejaDeServir() throws Exception {
        String token = registrar().get("token").asString();
        usuario().setActivo(false);
        usuarioRepository.flush();

        pedir("/api/salon", token).andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerEsPublicoYDocumentaElRegistro() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/auth/registro']").exists());
    }

    private JsonNode registrar() throws Exception {
        String respuesta = enviar("/api/auth/registro", cuerpoRegistro(email, "secreta123"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(8))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta);
    }

    private static String cuerpoRegistro(String email, String password) {
        return """
                {"salonNombre":"Barbería La Navaja","ciudad":"Medellín","direccion":"Calle 10 # 43-20",
                "telefono":"604 555 1234","nombre":"Camilo Ríos","email":"%s","password":"%s"}
                """.formatted(email, password);
    }

    private Usuario usuario() {
        return usuarioRepository.findByEmail(email).orElseThrow();
    }

    private ResultActions enviar(String ruta, String cuerpo) throws Exception {
        return mockMvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private ResultActions pedir(String ruta, String token) throws Exception {
        return mockMvc.perform(get(ruta).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private ResultActions configurar(String token, String cuerpo) throws Exception {
        return mockMvc.perform(put("/api/salon/configuracion").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }
}
