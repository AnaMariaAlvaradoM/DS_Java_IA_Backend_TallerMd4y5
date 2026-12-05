package com.devsenior.sillon.usuario.controller;

import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.seguridad.ConfiguracionSeguridad;
import com.devsenior.sillon.seguridad.FiltroAutenticacionJwt;
import com.devsenior.sillon.seguridad.ManejadorErroresSeguridad;
import com.devsenior.sillon.seguridad.ServicioJwt;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.dto.RespuestaEstilista;
import com.devsenior.sillon.usuario.dto.SolicitudEstilista;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.service.EstilistaService;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorEstilista.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ManejadorExcepcionesGlobal.class,
        ControladorEstilistaTest.ConfiguracionRelojPrueba.class
})
class ControladorEstilistaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EstilistaService estilistaService;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void crearEstilistaConDuenoDebeResponder201SinPassword() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        RespuestaEstilista respuesta = new RespuestaEstilista(5L, "Ana", "ana@navaja.co", true, List.of("Barba", "Corte"));
        when(estilistaService.crear(eq(10L), any(SolicitudEstilista.class))).thenReturn(respuesta);

        String body = """
                {
                  "nombre": "Ana",
                  "email": "ana@navaja.co",
                  "password": "Password123",
                  "servicioIds": [1, 2]
                }
                """;

        mockMvc.perform(post("/api/estilistas")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.email").value("ana@navaja.co"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.servicios[0]").value("Barba"))
                .andExpect(jsonPath("$.servicios[1]").value("Corte"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void crearEstilistaConLimitePlanGratisDebeResponder402() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(estilistaService.crear(eq(10L), any(SolicitudEstilista.class)))
                .thenThrow(new PagoRequeridoException("El plan GRATIS permite máximo 2 estilistas."));

        String body = """
                {
                  "nombre": "Tercero",
                  "email": "tercero@navaja.co",
                  "password": "Password123",
                  "servicioIds": [1]
                }
                """;

        mockMvc.perform(post("/api/estilistas")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.codigo").value(402));
    }

    @Test
    void crearEstilistaConCorreoDuplicadoDebeResponder409() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(estilistaService.crear(eq(10L), any(SolicitudEstilista.class)))
                .thenThrow(new ReglaDeNegocioException("El correo electrónico ya está registrado."));

        String body = """
                {
                  "nombre": "Ana",
                  "email": "duplicado@navaja.co",
                  "password": "Password123",
                  "servicioIds": [1]
                }
                """;

        mockMvc.perform(post("/api/estilistas")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value(409));
    }

    @Test
    void crearEstilistaConServicioDeOtroSalonDebeResponder404() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(estilistaService.crear(eq(10L), any(SolicitudEstilista.class)))
                .thenThrow(new RecursoNoEncontradoException("Uno o más servicios no existen o no pertenecen al salón."));

        String body = """
                {
                  "nombre": "Ana",
                  "email": "ana@navaja.co",
                  "password": "Password123",
                  "servicioIds": [999]
                }
                """;

        mockMvc.perform(post("/api/estilistas")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404));
    }

    @Test
    void crearEstilistaSinServiciosDebeResponder400() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        String body = """
                {
                  "nombre": "Ana",
                  "email": "ana@navaja.co",
                  "password": "Password123",
                  "servicioIds": []
                }
                """;

        mockMvc.perform(post("/api/estilistas")
                        .with(user(dueno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400))
                .andExpect(jsonPath("$.mensaje", containsString("servicioIds")));
    }

    @Test
    void listarEstilistasConEstilistaDebeResponder403() throws Exception {
        UsuarioPrincipal estilista = new UsuarioPrincipal(2L, 10L, "estilista@navaja.co", "hash", Rol.ESTILISTA, true);

        mockMvc.perform(get("/api/estilistas").with(user(estilista)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));
    }

    @Test
    void listarEstilistasConDuenoDebeResponder200() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@navaja.co", "hash", Rol.DUENO, true);
        when(estilistaService.listar(10L)).thenReturn(List.of(
                new RespuestaEstilista(5L, "Ana", "ana@navaja.co", true, List.of("Corte"))
        ));

        mockMvc.perform(get("/api/estilistas").with(user(dueno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].servicios[0]").value("Corte"));
    }

    @TestConfiguration
    static class ConfiguracionRelojPrueba {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-10-20T15:30:45Z"), ZoneId.of("America/Bogota"));
        }
    }
}
