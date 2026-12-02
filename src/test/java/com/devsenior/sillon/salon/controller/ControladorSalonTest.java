package com.devsenior.sillon.salon.controller;

import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.dto.RespuestaConfiguracionSalon;
import com.devsenior.sillon.salon.dto.RespuestaSalon;
import com.devsenior.sillon.salon.dto.SolicitudConfiguracionSalon;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorSalon.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ManejadorExcepcionesGlobal.class,
        ControladorSalonTest.ConfiguracionRelojPrueba.class
})
class ControladorSalonTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ServicioSalon servicioSalon;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void obtenerMiSalonSinTokenDebeResponder401ConFormatoUnico() throws Exception {
        mockMvc.perform(get("/api/salon"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.fecha").exists());
    }

    @Test
    void obtenerMiSalonConDuenoDebeUsarSalonIdDelPrincipalYResponder200() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(5L, 77L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        RespuestaSalon respuesta = new RespuestaSalon(
                77L,
                "Barbería La Navaja",
                "barberia-la-navaja",
                "Bogotá",
                "Calle 100",
                "3001234567",
                Plan.GRATIS,
                10,
                new RespuestaConfiguracionSalon(LocalTime.of(8, 0), LocalTime.of(19, 0), false, 30),
                LocalDateTime.of(2026, 12, 2, 10, 0, 0)
        );
        when(servicioSalon.obtenerMiSalon(77L)).thenReturn(respuesta);

        mockMvc.perform(get("/api/salon").with(user(dueno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(77))
                .andExpect(jsonPath("$.plan").value("GRATIS"))
                .andExpect(jsonPath("$.creditosIa").value(10))
                .andExpect(jsonPath("$.configuracion.intervaloMinutos").value(30));

        verify(servicioSalon).obtenerMiSalon(77L);
    }

    @Test
    void actualizarConfiguracionConIntervaloInvalidoDebeResponder400NombrandoCampo() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(5L, 77L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        String body = """
                {
                  "horaApertura": "08:00",
                  "horaCierre": "19:00",
                  "abreDomingos": false,
                  "intervaloMinutos": 10
                }
                """;

        mockMvc.perform(put("/api/salon/configuracion")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));
    }

    @Test
    void actualizarConfiguracionConAperturaDespuesDeCierreDebeResponder409() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(5L, 77L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(servicioSalon.actualizarConfiguracion(eq(77L), any(SolicitudConfiguracionSalon.class)))
                .thenThrow(new ReglaDeNegocioException("La hora de apertura debe ser anterior a la hora de cierre."));

        String body = """
                {
                  "horaApertura": "19:00",
                  "horaCierre": "08:00",
                  "abreDomingos": false,
                  "intervaloMinutos": 30
                }
                """;

        mockMvc.perform(put("/api/salon/configuracion")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value(409));
    }

    @TestConfiguration
    static class ConfiguracionRelojPrueba {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-10-20T15:30:45Z"), ZoneId.of("America/Bogota"));
        }
    }
}
