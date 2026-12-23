package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.usuario.model.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ConfiguracionSeguridadTest.ControladorPruebaSeguridad.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ConfiguracionSeguridadTest.ConfiguracionRelojPrueba.class,
        ConfiguracionSeguridadTest.ControladorPruebaSeguridad.class
})
class ConfiguracionSeguridadTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void rutasPublicasIncluyendoErrorDebenPermitirAccesoSinToken() throws Exception {
        mockMvc.perform(get("/api/publico/ping")).andExpect(status().isOk());
        mockMvc.perform(post("/api/pagos/webhook")).andExpect(status().isOk());
        mockMvc.perform(get("/api/pagos/resultado")).andExpect(status().isOk());
        mockMvc.perform(get("/error")).andExpect(status().isOk());
    }

    @Test
    void rutaProtegidaSinTokenDebeResponder401ConFormatoUnico() throws Exception {
        mockMvc.perform(get("/api/salon"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.fecha").exists());
    }

    @Test
    void duenoPuedeAccederASalonPeroRecibe403EnAdmin() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@sillon.co", "hash", Rol.DUENO, true);

        mockMvc.perform(get("/api/salon").with(user(dueno)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/salones").with(user(dueno)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.fecha").exists());
    }

    @Test
    void adminPuedeAccederAAdminPeroRecibe403EnSalon() throws Exception {
        UsuarioPrincipal admin = new UsuarioPrincipal(2L, null, "admin@sillon.co", "hash", Rol.ADMIN, true);

        mockMvc.perform(get("/api/admin/salones").with(user(admin)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/salon").with(user(admin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));
    }

    @Test
    void estilistaPuedeListarServiciosPeroRecibe403AlCrearOEditar() throws Exception {
        UsuarioPrincipal estilista = new UsuarioPrincipal(3L, 10L, "estilista@sillon.co", "hash", Rol.ESTILISTA, true);

        mockMvc.perform(get("/api/servicios").with(user(estilista)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/servicios").with(user(estilista)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));

        mockMvc.perform(put("/api/servicios/1").with(user(estilista)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));

        mockMvc.perform(post("/api/pagos/suscripcion").with(user(estilista)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));

        mockMvc.perform(post("/api/pagos/creditos").with(user(estilista)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));
    }

    @TestConfiguration
    static class ConfiguracionRelojPrueba {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-10-20T15:30:45Z"), ZoneId.of("America/Bogota"));
        }
    }

    @RestController
    static class ControladorPruebaSeguridad {

        @GetMapping("/api/publico/ping")
        String publico() {
            return "ok";
        }

        @PostMapping("/api/pagos/webhook")
        String webhook() {
            return "ok";
        }

        @GetMapping("/api/pagos/resultado")
        String resultadoPago() {
            return "ok";
        }

        @GetMapping("/error")
        String error() {
            return "ok";
        }

        @GetMapping("/api/salon")
        String salon() {
            return "ok";
        }

        @GetMapping("/api/admin/salones")
        String admin() {
            return "ok";
        }

        @GetMapping("/api/servicios")
        String listarServicios() {
            return "ok";
        }

        @PostMapping("/api/servicios")
        String crearServicio() {
            return "ok";
        }

        @PutMapping("/api/servicios/1")
        String actualizarServicio() {
            return "ok";
        }

        @PostMapping("/api/pagos/suscripcion")
        String suscripcion() {
            return "ok";
        }

        @PostMapping("/api/pagos/creditos")
        String creditos() {
            return "ok";
        }
    }
}
