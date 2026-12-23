package com.devsenior.sillon.cita.controller;

import com.devsenior.sillon.cita.dto.RespuestaCita;
import com.devsenior.sillon.cita.dto.RespuestaRecordatorio;
import com.devsenior.sillon.cita.dto.SolicitudCita;
import com.devsenior.sillon.cita.model.EstadoCita;
import com.devsenior.sillon.cita.model.OrigenCita;
import com.devsenior.sillon.cita.service.CitaService;
import com.devsenior.sillon.cita.service.RecordatorioService;
import com.devsenior.sillon.compartido.excepcion.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.ia.dto.FacturaIA;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorCita.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ManejadorExcepcionesGlobal.class,
        ControladorCitaTest.ConfiguracionRelojPrueba.class
})
class ControladorCitaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CitaService citaService;

    @MockitoBean
    private RecordatorioService recordatorioService;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void crearCitaConDuenoDebeResponder201() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        RespuestaCita respuesta = crearRespuestaEjemplo(100L, EstadoCita.CONFIRMADA);
        when(citaService.crearCitaSalon(eq(10L), any(SolicitudCita.class))).thenReturn(respuesta);

        String body = """
                {
                  "clienteNombre": "Laura Ruiz",
                  "clienteTelefono": "+573001112233",
                  "servicioId": 5,
                  "estilistaId": 8,
                  "inicio": "2026-12-10T10:00:00",
                  "nota": "Puntual"
                }
                """;

        mockMvc.perform(post("/api/citas")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.estado").value("CONFIRMADA"))
                .andExpect(jsonPath("$.origen").value("SALON"));
    }

    @Test
    void crearCitaConEstilistaDebeResponder403() throws Exception {
        UsuarioPrincipal estilista = new UsuarioPrincipal(8L, 10L, "ana@navaja.co", "hash", Rol.ESTILISTA, true);

        String body = """
                {
                  "clienteNombre": "Laura Ruiz",
                  "clienteTelefono": "+573001112233",
                  "servicioId": 5,
                  "estilistaId": 8,
                  "inicio": "2026-12-10T10:00:00"
                }
                """;

        mockMvc.perform(post("/api/citas")
                        .with(user(estilista))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void listarCitasConEstilistaYFechaDebeResponder200() throws Exception {
        UsuarioPrincipal estilista = new UsuarioPrincipal(8L, 10L, "ana@navaja.co", "hash", Rol.ESTILISTA, true);
        when(citaService.listarPorDia(10L, 8L, Rol.ESTILISTA, LocalDate.of(2026, 12, 10)))
                .thenReturn(List.of(crearRespuestaEjemplo(100L, EstadoCita.CONFIRMADA)));

        mockMvc.perform(get("/api/citas")
                        .param("fecha", "2026-12-10")
                        .with(user(estilista)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(100));
    }

    @Test
    void cambiarEstadoDebeMapearCodigosDeDominio403_404_409() throws Exception {
        UsuarioPrincipal estilista = new UsuarioPrincipal(8L, 10L, "ana@navaja.co", "hash", Rol.ESTILISTA, true);

        when(citaService.cambiarEstado(10L, 100L, 8L, Rol.ESTILISTA, EstadoCita.COMPLETADA))
                .thenReturn(crearRespuestaEjemplo(100L, EstadoCita.COMPLETADA));

        mockMvc.perform(patch("/api/citas/100/estado")
                        .with(user(estilista))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"COMPLETADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"));

        when(citaService.cambiarEstado(10L, 100L, 8L, Rol.ESTILISTA, EstadoCita.CANCELADA))
                .thenThrow(new AccionNoPermitidaException("Prohibido"));
        mockMvc.perform(patch("/api/citas/100/estado")
                        .with(user(estilista))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CANCELADA\"}"))
                .andExpect(status().isForbidden());

        when(citaService.cambiarEstado(10L, 999L, 8L, Rol.ESTILISTA, EstadoCita.COMPLETADA))
                .thenThrow(new RecursoNoEncontradoException("No encontrada"));
        mockMvc.perform(patch("/api/citas/999/estado")
                        .with(user(estilista))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"COMPLETADA\"}"))
                .andExpect(status().isNotFound());

        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(citaService.cambiarEstado(10L, 100L, 1L, Rol.DUENO, EstadoCita.PENDIENTE))
                .thenThrow(new ReglaDeNegocioException("Transición inválida"));
        mockMvc.perform(patch("/api/citas/100/estado")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"PENDIENTE\"}"))
                .andExpect(status().isConflict());
    }

    private RespuestaCita crearRespuestaEjemplo(Long id, EstadoCita estado) {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 10, 0);
        LocalDateTime creacion = LocalDateTime.of(2026, 12, 1, 9, 0);
        LocalDateTime actualizacion = LocalDateTime.of(2026, 12, 1, 9, 5);
        return new RespuestaCita(
                id,
                inicio,
                inicio.plusMinutes(45),
                estado,
                OrigenCita.SALON,
                30000,
                5L,
                "Corte clásico",
                8L,
                "Ana Gómez",
                "Laura Ruiz",
                "+573001112233",
                "Puntual",
                creacion,
                actualizacion
        );
    }

    @TestConfiguration
    static class ConfiguracionRelojPrueba {
        @Bean
        Clock reloj() {
            return Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZoneId.of("America/Bogota"));
        }
    }
}
