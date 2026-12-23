package com.devsenior.sillon.chat.controller;

import com.devsenior.sillon.chat.dto.RespuestaSolicitudContacto;
import com.devsenior.sillon.chat.model.EstadoSolicitudContacto;
import com.devsenior.sillon.chat.model.MotivoEscalamiento;
import com.devsenior.sillon.chat.service.SolicitudContactoService;
import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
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
import java.time.ZoneId;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorSolicitudContacto.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ManejadorExcepcionesGlobal.class,
        ControladorSolicitudContactoTest.ConfiguracionRelojPrueba.class
})
class ControladorSolicitudContactoTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SolicitudContactoService solicitudContactoService;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void listarSolicitudesSinTokenDebeResponder401() throws Exception {
        mockMvc.perform(get("/api/solicitudes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));
    }

    @Test
    void listarSolicitudesConEstilistaDebeResponder403() throws Exception {
        UsuarioPrincipal estilista = new UsuarioPrincipal(2L, 10L, "estilista@navaja.co", "hash", Rol.ESTILISTA, true);

        mockMvc.perform(get("/api/solicitudes").with(user(estilista)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));
    }

    @Test
    void listarSolicitudesConDuenoDebeResponder200() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        RespuestaSolicitudContacto item = new RespuestaSolicitudContacto(
                5L,
                "Laura Ruiz",
                "3001112233",
                "Quiero reservar para el sábado",
                MotivoEscalamiento.PEDIDO_POR_IA,
                EstadoSolicitudContacto.PENDIENTE,
                LocalDateTime.of(2026, 10, 20, 10, 30)
        );
        when(solicitudContactoService.listarPorSalon(10L)).thenReturn(List.of(item));

        mockMvc.perform(get("/api/solicitudes").with(user(dueno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].clienteNombre").value("Laura Ruiz"))
                .andExpect(jsonPath("$[0].motivo").value("PEDIDO_POR_IA"))
                .andExpect(jsonPath("$[0].estado").value("PENDIENTE"));
    }

    @Test
    void marcarAtendidaConDuenoDebeResponder200() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        RespuestaSolicitudContacto atendida = new RespuestaSolicitudContacto(
                5L,
                "Laura Ruiz",
                "3001112233",
                "Quiero reservar para el sábado",
                MotivoEscalamiento.PEDIDO_POR_IA,
                EstadoSolicitudContacto.ATENDIDA,
                LocalDateTime.of(2026, 10, 20, 10, 30)
        );
        when(solicitudContactoService.marcarAtendida(10L, 5L)).thenReturn(atendida);

        mockMvc.perform(patch("/api/solicitudes/5/atendida").with(user(dueno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.estado").value("ATENDIDA"));
    }

    @Test
    void marcarAtendidaDeOtroSalonDebeResponder404() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(solicitudContactoService.marcarAtendida(10L, 99L))
                .thenThrow(new RecursoNoEncontradoException("Solicitud de contacto no encontrada."));

        mockMvc.perform(patch("/api/solicitudes/99/atendida").with(user(dueno)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404));
    }

    @Test
    void marcarAtendidaYaAtendidaDebeResponder409() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(solicitudContactoService.marcarAtendida(10L, 5L))
                .thenThrow(new ReglaDeNegocioException("La solicitud de contacto ya fue marcada como atendida."));

        mockMvc.perform(patch("/api/solicitudes/5/atendida").with(user(dueno)))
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
