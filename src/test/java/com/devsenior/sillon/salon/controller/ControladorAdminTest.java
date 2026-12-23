package com.devsenior.sillon.salon.controller;

import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.salon.dto.RespuestaConfiguracionSalon;
import com.devsenior.sillon.salon.dto.RespuestaSalon;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.service.ServicioSalon;
import com.devsenior.sillon.seguridad.ConfiguracionSeguridad;
import com.devsenior.sillon.seguridad.FiltroAutenticacionJwt;
import com.devsenior.sillon.seguridad.ManejadorErroresSeguridad;
import com.devsenior.sillon.seguridad.ServicioJwt;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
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

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorAdmin.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ManejadorExcepcionesGlobal.class,
        ControladorAdminTest.ConfiguracionRelojPrueba.class
})
class ControladorAdminTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ServicioSalon servicioSalon;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void listarSalonesSinTokenDebeResponder401ConFormatoUnico() throws Exception {
        mockMvc.perform(get("/api/admin/salones"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.fecha").exists());

        verifyNoInteractions(servicioSalon);
    }

    @Test
    void listarSalonesConDuenoDebeResponder403ConFormatoUnico() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(5L, 77L, "dueno@navaja.co", "hash", Rol.DUENO, true);

        mockMvc.perform(get("/api/admin/salones").with(user(dueno)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.fecha").exists());

        verifyNoInteractions(servicioSalon);
    }

    @Test
    void listarSalonesConAdminDebeResponder200() throws Exception {
        UsuarioPrincipal admin = new UsuarioPrincipal(1L, null, "admin@sillon.co", "hash", Rol.ADMIN, true);
        RespuestaSalon salon = new RespuestaSalon(
                10L,
                "Barbería La Navaja",
                "barberia-la-navaja",
                "Bogotá",
                "Calle 100",
                "3001234567",
                Plan.PRO,
                310,
                new RespuestaConfiguracionSalon(LocalTime.of(8, 0), LocalTime.of(19, 0), false, 30),
                LocalDateTime.of(2026, 12, 2, 10, 0, 0)
        );
        when(servicioSalon.listarTodos()).thenReturn(List.of(salon));

        mockMvc.perform(get("/api/admin/salones").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].nombre").value("Barbería La Navaja"))
                .andExpect(jsonPath("$[0].plan").value("PRO"));

        verify(servicioSalon).listarTodos();
    }

    @TestConfiguration
    static class ConfiguracionRelojPrueba {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-02T15:00:00Z"), ZoneId.of("America/Bogota"));
        }
    }
}
