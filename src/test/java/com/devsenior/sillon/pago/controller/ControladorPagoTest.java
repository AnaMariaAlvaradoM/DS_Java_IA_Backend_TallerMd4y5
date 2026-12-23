package com.devsenior.sillon.pago.controller;

import com.devsenior.sillon.compartido.excepcion.ErrorPasarelaException;
import com.devsenior.sillon.compartido.excepcion.FirmaInvalidaException;
import com.devsenior.sillon.compartido.excepcion.ManejadorExcepcionesGlobal;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.pago.dto.RespuestaSesionPago;
import com.devsenior.sillon.pago.dto.RespuestaWebhook;
import com.devsenior.sillon.pago.model.TipoCompra;
import com.devsenior.sillon.pago.service.ServicioPago;
import com.devsenior.sillon.pago.service.ServicioWebhook;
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
import java.time.ZoneId;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorPago.class)
@Import({
        ConfiguracionSeguridad.class,
        ManejadorErroresSeguridad.class,
        FiltroAutenticacionJwt.class,
        ManejadorExcepcionesGlobal.class,
        ControladorPagoTest.ConfiguracionRelojPrueba.class
})
class ControladorPagoTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ServicioPago servicioPago;

    @MockitoBean
    private ServicioWebhook servicioWebhook;

    @MockitoBean
    private ServicioJwt servicioJwt;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void iniciarSuscripcionComoDuenoDebeResponder200() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@sillon.co", "hash", Rol.DUENO, true);
        when(servicioPago.crearSesionPago(10L, "dueno@sillon.co", TipoCompra.SUSCRIPCION_PRO))
                .thenReturn(new RespuestaSesionPago(TipoCompra.SUSCRIPCION_PRO, "cs_123", "https://checkout.stripe.com/cs_123"));

        mockMvc.perform(post("/api/pagos/suscripcion").with(user(dueno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("SUSCRIPCION_PRO"))
                .andExpect(jsonPath("$.sesionId").value("cs_123"))
                .andExpect(jsonPath("$.urlPago").value("https://checkout.stripe.com/cs_123"));
    }

    @Test
    void comprarCreditosComoDuenoDebeResponder200() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@sillon.co", "hash", Rol.DUENO, true);
        when(servicioPago.crearSesionPago(10L, "dueno@sillon.co", TipoCompra.PAQUETE_CREDITOS))
                .thenReturn(new RespuestaSesionPago(TipoCompra.PAQUETE_CREDITOS, "cs_456", "https://checkout.stripe.com/cs_456"));

        mockMvc.perform(post("/api/pagos/creditos").with(user(dueno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("PAQUETE_CREDITOS"))
                .andExpect(jsonPath("$.sesionId").value("cs_456"))
                .andExpect(jsonPath("$.urlPago").value("https://checkout.stripe.com/cs_456"));
    }

    @Test
    void iniciarSuscripcionCuandoYaEsProDebeResponder409() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@sillon.co", "hash", Rol.DUENO, true);
        when(servicioPago.crearSesionPago(10L, "dueno@sillon.co", TipoCompra.SUSCRIPCION_PRO))
                .thenThrow(new ReglaDeNegocioException("El salón ya cuenta con el plan PRO."));

        mockMvc.perform(post("/api/pagos/suscripcion").with(user(dueno)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value(409));
    }

    @Test
    void comprarCreditosCuandoStripeFallaDebeResponder502() throws Exception {
        UsuarioPrincipal dueno = new UsuarioPrincipal(1L, 10L, "dueno@sillon.co", "hash", Rol.DUENO, true);
        when(servicioPago.crearSesionPago(10L, "dueno@sillon.co", TipoCompra.PAQUETE_CREDITOS))
                .thenThrow(new ErrorPasarelaException("Error en Stripe"));

        mockMvc.perform(post("/api/pagos/creditos").with(user(dueno)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.codigo").value(502));
    }

    @Test
    void resultadoPagoPublicoDebeResponder200() throws Exception {
        mockMvc.perform(get("/api/pagos/resultado").param("estado", "exito"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("exito"))
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(get("/api/pagos/resultado").param("estado", "cancelado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("cancelado"))
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void webhookValidoDebeResponder200() throws Exception {
        when(servicioWebhook.procesar("{\"id\":\"evt_1\"}", "sig_valida"))
                .thenReturn(new RespuestaWebhook(true, true));

        mockMvc.perform(post("/api/pagos/webhook")
                        .header("Stripe-Signature", "sig_valida")
                        .content("{\"id\":\"evt_1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recibido").value(true))
                .andExpect(jsonPath("$.procesado").value(true));
    }

    @Test
    void webhookSinFirmaOFirmaInvalidaDebeResponder400() throws Exception {
        when(servicioWebhook.procesar("{\"id\":\"evt_1\"}", null))
                .thenThrow(new FirmaInvalidaException("Falta el cuerpo o la cabecera Stripe-Signature."));

        mockMvc.perform(post("/api/pagos/webhook")
                        .content("{\"id\":\"evt_1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));
    }

    @TestConfiguration
    static class ConfiguracionRelojPrueba {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-10-20T15:30:45Z"), ZoneId.of("America/Bogota"));
        }
    }
}
