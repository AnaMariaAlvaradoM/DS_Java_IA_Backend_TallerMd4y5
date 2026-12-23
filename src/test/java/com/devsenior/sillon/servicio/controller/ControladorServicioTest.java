package com.devsenior.sillon.servicio.controller;

import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.seguridad.ConfiguracionSeguridad;
import com.devsenior.sillon.seguridad.FiltroAutenticacionJwt;
import com.devsenior.sillon.seguridad.ManejadorErroresSeguridad;
import com.devsenior.sillon.seguridad.ServicioJwt;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.dto.RespuestaServicio;
import com.devsenior.sillon.servicio.dto.SolicitudServicio;
import com.devsenior.sillon.servicio.service.ServicioService;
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
import java.time.ZoneId;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorServicio.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ManejadorExcepcionesGlobal.class,
        ControladorServicioTest.ConfiguracionRelojPrueba.class
})
class ControladorServicioTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ServicioService servicioService;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void crearServicioConDuenoDebeResponder201() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        RespuestaServicio respuesta = new RespuestaServicio(1L, "Corte clásico", "Con tijera", 30, 35000, true);
        when(servicioService.crear(eq(10L), any(SolicitudServicio.class))).thenReturn(respuesta);

        String body = """
                {
                  "nombre": "Corte clásico",
                  "descripcion": "Con tijera",
                  "duracionMinutos": 30,
                  "precio": 35000
                }
                """;

        mockMvc.perform(post("/api/servicios")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Corte clásico"))
                .andExpect(jsonPath("$.duracionMinutos").value(30))
                .andExpect(jsonPath("$.precio").value(35000))
                .andExpect(jsonPath("$.activo").value(true));

        verify(servicioService).crear(eq(10L), any(SolicitudServicio.class));
    }

    @Test
    void crearServicioConDuracionYPrecioInvalidosDebeResponder400NombrandoCampos() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        String body = """
                {
                  "nombre": "Corte express",
                  "duracionMinutos": 5,
                  "precio": -1000
                }
                """;

        mockMvc.perform(post("/api/servicios")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400))
                .andExpect(jsonPath("$.mensaje", containsString("duracionMinutos")))
                .andExpect(jsonPath("$.mensaje", containsString("precio")));
    }

    @Test
    void crearServicioConEstilistaDebeResponder403() throws Exception {
        UsuarioPrincipal estilista = new UsuarioPrincipal(2L, 10L, "estilista@navaja.co", "hash", Rol.ESTILISTA, true);
        String body = """
                {
                  "nombre": "Corte",
                  "duracionMinutos": 30,
                  "precio": 35000
                }
                """;

        mockMvc.perform(post("/api/servicios")
                        .with(user(estilista))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));
    }

    @Test
    void listarServiciosSinTokenDebeResponder401() throws Exception {
        mockMvc.perform(get("/api/servicios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));
    }

    @Test
    void listarServiciosConEstilistaDebeResponder200() throws Exception {
        UsuarioPrincipal estilista = new UsuarioPrincipal(2L, 10L, "estilista@navaja.co", "hash", Rol.ESTILISTA, true);
        when(servicioService.listar(10L)).thenReturn(List.of(
                new RespuestaServicio(1L, "Corte", null, 30, 35000, true)
        ));

        mockMvc.perform(get("/api/servicios").with(user(estilista)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Corte"));

        verify(servicioService).listar(10L);
    }

    @Test
    void actualizarServicioDeOtroSalonDebeResponder404() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(servicioService.actualizar(eq(10L), eq(99L), any(SolicitudServicio.class)))
                .thenThrow(new RecursoNoEncontradoException("Servicio no encontrado."));

        String body = """
                {
                  "nombre": "Corte",
                  "duracionMinutos": 30,
                  "precio": 35000,
                  "activo": true
                }
                """;

        mockMvc.perform(put("/api/servicios/99")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404));
    }

    @Test
    void actualizarServicioPropioDebeResponder200() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        RespuestaServicio actualizado = new RespuestaServicio(3L, "Barba", "Perfilado", 25, 22000, false);
        when(servicioService.actualizar(eq(10L), eq(3L), any(SolicitudServicio.class))).thenReturn(actualizado);

        String body = """
                {
                  "nombre": "Barba",
                  "descripcion": "Perfilado",
                  "duracionMinutos": 25,
                  "precio": 22000,
                  "activo": false
                }
                """;

        mockMvc.perform(put("/api/servicios/3")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.activo").value(false));
    }

    @TestConfiguration
    static class ConfiguracionRelojPrueba {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-10-20T15:30:45Z"), ZoneId.of("America/Bogota"));
        }
    }
}
