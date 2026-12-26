package com.devsenior.sillon.compartido;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

class ManejadorErroresTest {

    /** 1:00 a. m. en UTC: en Colombia todavía son las 8:00 p. m. del día anterior. */
    private static final Clock RELOJ_FIJO =
            Clock.fixed(Instant.parse("2026-10-21T01:00:00Z"), ZoneId.of("America/Bogota"));

    private MockMvc mockMvc;

    @BeforeEach
    void preparar() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
                .setControllerAdvice(new ManejadorErrores(RELOJ_FIJO))
                .build();
    }

    @ParameterizedTest(name = "{0} responde {1}")
    @CsvSource({
            "no-encontrado, 404, Not Found",
            "regla-negocio, 409, Conflict",
            "pago-requerido, 402, Payment Required",
            "accion-no-permitida, 403, Forbidden",
            "credenciales-invalidas, 401, Unauthorized",
            "firma-invalida, 400, Bad Request",
            "pasarela, 502, Bad Gateway",
            "ia-no-disponible, 503, Service Unavailable"
    })
    void cadaExcepcionRespondeConSuCodigoYLosCuatroCampos(String caso, int codigo, String error) throws Exception {
        mockMvc.perform(get("/prueba/errores/" + caso))
                .andExpect(status().is(codigo))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.error").value(error))
                .andExpect(jsonPath("$.mensaje").value("mensaje de prueba"))
                .andExpect(jsonPath("$.fecha").value("2026-10-20T20:00:00"));
    }

    @Test
    void laValidacionNombraLosCamposQueFallaron() throws Exception {
        mockMvc.perform(post("/prueba/datos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sin-arroba\",\"password\":\"corta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("email: no es un correo válido; password: es muy corta"));
    }

    @Test
    void unJsonMalFormadoResponde400() throws Exception {
        mockMvc.perform(post("/prueba/datos").contentType(MediaType.APPLICATION_JSON).content("{\"email\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));
    }

    @Test
    void unParametroFaltanteResponde400YLoNombra() throws Exception {
        mockMvc.perform(get("/prueba/parametro"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("servicioId")));
    }

    @Test
    void unParametroConTipoInvalidoResponde400YLoNombra() throws Exception {
        mockMvc.perform(get("/prueba/parametro").param("servicioId", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("servicioId")));
    }

    @Test
    void unMetodoNoPermitidoConservaSuCodigo() throws Exception {
        mockMvc.perform(post("/prueba/parametro"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.codigo").value(405));
    }

    @Test
    void unErrorInesperadoResponde500SinDetallesInternos() throws Exception {
        mockMvc.perform(get("/prueba/errores/inesperado"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.codigo").value(500))
                .andExpect(jsonPath("$.mensaje").value(not(containsString("detalle interno"))));
    }

    @Test
    void unDatoRepetidoEnLaBaseResponde409SinDetallesInternos() throws Exception {
        mockMvc.perform(get("/prueba/errores/dato-repetido"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(not(containsString("detalle interno"))));
    }

    record Datos(@Email(message = "no es un correo válido") String email,
            @Size(min = 8, message = "es muy corta") String password) {
    }

    @RestController
    static class ControladorDePrueba {

        @GetMapping("/prueba/errores/{caso}")
        void lanzar(@PathVariable("caso") String caso) {
            String mensaje = "mensaje de prueba";
            throw switch (caso) {
                case "no-encontrado" -> new NoEncontradoException(mensaje);
                case "regla-negocio" -> new ReglaNegocioException(mensaje);
                case "pago-requerido" -> new PagoRequeridoException(mensaje);
                case "accion-no-permitida" -> new AccionNoPermitidaException(mensaje);
                case "credenciales-invalidas" -> new CredencialesInvalidasException(mensaje);
                case "firma-invalida" -> new FirmaInvalidaException(mensaje);
                case "pasarela" -> new PasarelaException(mensaje);
                case "ia-no-disponible" -> new IaNoDisponibleException(mensaje);
                case "dato-repetido" -> new DataIntegrityViolationException("detalle interno");
                default -> new IllegalStateException("detalle interno");
            };
        }

        @PostMapping("/prueba/datos")
        void recibir(@Valid @RequestBody Datos datos) {
        }

        @GetMapping("/prueba/parametro")
        void parametro(@RequestParam("servicioId") Long servicioId) {
        }
    }
}
