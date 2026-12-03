package com.devsenior.sillon.publico.controller;

import com.devsenior.sillon.cita.dto.RespuestaCita;
import com.devsenior.sillon.cita.dto.SolicitudCita;
import com.devsenior.sillon.cita.model.EstadoCita;
import com.devsenior.sillon.cita.model.OrigenCita;
import com.devsenior.sillon.cita.service.CitaService;
import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.publico.dto.RespuestaCatalogoPublico;
import com.devsenior.sillon.publico.dto.RespuestaDisponibilidad;
import com.devsenior.sillon.publico.dto.RespuestaEstilistaPublico;
import com.devsenior.sillon.publico.dto.RespuestaServicioPublico;
import com.devsenior.sillon.publico.service.CatalogoService;
import com.devsenior.sillon.publico.service.DisponibilidadService;
import com.devsenior.sillon.seguridad.ConfiguracionSeguridad;
import com.devsenior.sillon.seguridad.FiltroAutenticacionJwt;
import com.devsenior.sillon.seguridad.ManejadorErroresSeguridad;
import com.devsenior.sillon.seguridad.ServicioJwt;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorPublico.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ManejadorExcepcionesGlobal.class,
        ControladorPublicoTest.ConfiguracionRelojPrueba.class
})
class ControladorPublicoTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogoService catalogoService;

    @MockitoBean
    private DisponibilidadService disponibilidadService;

    @MockitoBean
    private CitaService citaService;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void obtenerCatalogoPublicoSinAutenticacionDebeResponder200YSinCorreos() throws Exception {
        RespuestaCatalogoPublico respuesta = new RespuestaCatalogoPublico(
                "La Navaja",
                "la-navaja",
                "Bogotá",
                "Calle 85 # 12-30",
                "3001234567",
                "Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.",
                List.of(new RespuestaServicioPublico(1L, "Corte clásico", "Con tijera", 30, 35000)),
                List.of(new RespuestaEstilistaPublico(10L, "Ana López", List.of(1L)))
        );
        when(catalogoService.obtenerPorSlug("la-navaja")).thenReturn(respuesta);

        mockMvc.perform(get("/api/publico/salones/la-navaja"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("@"))))
                .andExpect(jsonPath("$.nombre").value("La Navaja"))
                .andExpect(jsonPath("$.slug").value("la-navaja"))
                .andExpect(jsonPath("$.ciudad").value("Bogotá"))
                .andExpect(jsonPath("$.direccion").value("Calle 85 # 12-30"))
                .andExpect(jsonPath("$.telefono").value("3001234567"))
                .andExpect(jsonPath("$.horario").value("Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m."))
                .andExpect(jsonPath("$.servicios[0].id").value(1))
                .andExpect(jsonPath("$.servicios[0].nombre").value("Corte clásico"))
                .andExpect(jsonPath("$.estilistas[0].id").value(10))
                .andExpect(jsonPath("$.estilistas[0].nombre").value("Ana López"))
                .andExpect(jsonPath("$.estilistas[0].servicioIds[0]").value(1));
    }

    @Test
    void obtenerCatalogoDeSlugInexistenteDebeResponder404() throws Exception {
        when(catalogoService.obtenerPorSlug("inexistente"))
                .thenThrow(new RecursoNoEncontradoException("Salón no encontrado"));

        mockMvc.perform(get("/api/publico/salones/inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Salón no encontrado"));
    }

    @Test
    void consultarDisponibilidadConParametrosCompletosDebeResponder200() throws Exception {
        LocalDate fecha = LocalDate.of(2026, 12, 10);
        RespuestaDisponibilidad respuesta = new RespuestaDisponibilidad(
                fecha,
                "Corte clásico",
                "Ana López",
                45,
                List.of(LocalTime.of(8, 0), LocalTime.of(11, 0))
        );
        when(disponibilidadService.consultar("la-navaja", 1L, 10L, fecha)).thenReturn(respuesta);

        mockMvc.perform(get("/api/publico/salones/la-navaja/disponibilidad")
                        .param("servicioId", "1")
                        .param("estilistaId", "10")
                        .param("fecha", "2026-12-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fecha").value("2026-12-10"))
                .andExpect(jsonPath("$.servicio").value("Corte clásico"))
                .andExpect(jsonPath("$.estilista").value("Ana López"))
                .andExpect(jsonPath("$.duracionMinutos").value(45))
                .andExpect(jsonPath("$.horariosLibres[0]").value("08:00:00"))
                .andExpect(jsonPath("$.horariosLibres[1]").value("11:00:00"));
    }

    @Test
    void consultarDisponibilidadSinAlgunParametroDebeResponder400() throws Exception {
        mockMvc.perform(get("/api/publico/salones/la-navaja/disponibilidad")
                        .param("servicioId", "1")
                        .param("fecha", "2026-12-10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reservarEnLineaValidoDebeResponder201PendienteYEnLinea() throws Exception {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 10, 0);
        RespuestaCita respuesta = new RespuestaCita(
                50L,
                inicio,
                inicio.plusMinutes(45),
                EstadoCita.PENDIENTE,
                OrigenCita.EN_LINEA,
                35000,
                1L,
                "Corte clásico",
                10L,
                "Ana López",
                "Laura Ruiz",
                "+573001112233",
                null,
                inicio,
                inicio
        );
        when(citaService.reservarEnLineaPorSlug(eq("la-navaja"), any(SolicitudCita.class))).thenReturn(respuesta);

        String body = """
                {
                  "clienteNombre": "Laura Ruiz",
                  "clienteTelefono": "3001112233",
                  "servicioId": 1,
                  "estilistaId": 10,
                  "inicio": "2026-12-10T10:00:00"
                }
                """;

        mockMvc.perform(post("/api/publico/salones/la-navaja/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.origen").value("EN_LINEA"));
    }

    @Test
    void reservarEnLineaConConflictoDeAgendaDebeResponder409() throws Exception {
        when(citaService.reservarEnLineaPorSlug(eq("la-navaja"), any(SolicitudCita.class)))
                .thenThrow(new ReglaDeNegocioException("El estilista ya tiene una cita en ese horario."));

        String body = """
                {
                  "clienteNombre": "Laura Ruiz",
                  "clienteTelefono": "3001112233",
                  "servicioId": 1,
                  "estilistaId": 10,
                  "inicio": "2026-12-10T10:00:00"
                }
                """;

        mockMvc.perform(post("/api/publico/salones/la-navaja/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @TestConfiguration
    static class ConfiguracionRelojPrueba {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-10-20T15:30:45Z"), ZoneId.of("America/Bogota"));
        }
    }
}
