package com.devsenior.sillon.auth.controller;

import com.devsenior.sillon.auth.dto.RespuestaAuth;
import com.devsenior.sillon.auth.dto.SolicitudLogin;
import com.devsenior.sillon.auth.dto.SolicitudRegistro;
import com.devsenior.sillon.auth.service.ServicioAuth;
import com.devsenior.sillon.compartido.excepcion.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.usuario.model.Rol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.ZoneId;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ControladorAuthTest {

    @Mock
    private ServicioAuth servicioAuth;

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ControladorAuth(servicioAuth))
                .setControllerAdvice(new ManejadorExcepcionesGlobal(Clock.system(ZoneId.of("America/Bogota"))))
                .build();
    }

    @Test
    void registroValidoDebeResponder201ConToken() throws Exception {
        RespuestaAuth respuesta = new RespuestaAuth(
                "jwt-token",
                "Bearer",
                60L,
                1L,
                "Carlos",
                Rol.DUENO,
                10L,
                "barberia-la-navaja"
        );
        when(servicioAuth.registrar(any(SolicitudRegistro.class))).thenReturn(respuesta);

        String body = """
                {
                  "salonNombre": "Barbería La Navaja",
                  "ciudad": "Bogotá",
                  "direccion": "Calle 100 # 15-20",
                  "telefono": "3001234567",
                  "nombre": "Carlos",
                  "email": "carlos@navaja.co",
                  "password": "claveSegura123"
                }
                """;

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.rol").value("DUENO"))
                .andExpect(jsonPath("$.salonId").value(10))
                .andExpect(jsonPath("$.salonSlug").value("barberia-la-navaja"));
    }

    @Test
    void registroConDatosInvalidosDebeResponder400() throws Exception {
        String bodyInvalido = """
                {
                  "salonNombre": "",
                  "ciudad": "Bogotá",
                  "direccion": "Calle 100",
                  "telefono": "3001234567",
                  "nombre": "Carlos",
                  "email": "no-es-correo",
                  "password": "123"
                }
                """;

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));
    }

    @Test
    void registroConCorreoDuplicadoDebeResponder409() throws Exception {
        when(servicioAuth.registrar(any(SolicitudRegistro.class)))
                .thenThrow(new ReglaDeNegocioException("El correo electrónico ya está registrado"));

        String body = """
                {
                  "salonNombre": "Barbería La Navaja",
                  "ciudad": "Bogotá",
                  "direccion": "Calle 100 # 15-20",
                  "telefono": "3001234567",
                  "nombre": "Carlos",
                  "email": "carlos@navaja.co",
                  "password": "claveSegura123"
                }
                """;

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value(409));
    }

    @Test
    void loginValidoDebeResponder200ConToken() throws Exception {
        RespuestaAuth respuesta = new RespuestaAuth(
                "jwt-login",
                "Bearer",
                60L,
                1L,
                "Carlos",
                Rol.DUENO,
                10L,
                "barberia-la-navaja"
        );
        when(servicioAuth.login(any(SolicitudLogin.class))).thenReturn(respuesta);

        String body = """
                {
                  "email": "carlos@navaja.co",
                  "password": "claveSegura123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-login"))
                .andExpect(jsonPath("$.rol").value("DUENO"));
    }

    @Test
    void loginConCredencialesInvalidasDebeResponder401ConMensajeGenerico() throws Exception {
        when(servicioAuth.login(any(SolicitudLogin.class)))
                .thenThrow(new CredencialesInvalidasException("Credenciales inválidas"));

        String body = """
                {
                  "email": "carlos@navaja.co",
                  "password": "incorrecta"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401))
                .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas"));
    }
}
