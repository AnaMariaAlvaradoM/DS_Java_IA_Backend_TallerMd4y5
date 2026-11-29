package com.devsenior.sillon.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.RespuestaIAInvalidaException;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.RespuestaIA;
import com.devsenior.sillon.publico.PublicoServicio;
import com.devsenior.sillon.salon.CreditoIaServicio;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

import tools.jackson.databind.ObjectMapper;

class ChatServicioTest {

    private static final String RESPUESTA_SEGURA =
            "Una persona de nuestro equipo revisará su solicitud y lo contactará pronto.";

    private SalonRepository salonRepository;
    private PublicoServicio publicoServicio;
    private SolicitudServicio solicitudServicio;
    private CreditoIaServicio creditoIaServicio;
    private AsistenteIA asistenteIA;
    private ChatServicio servicio;

    @BeforeEach
    void setUp() {
        salonRepository = mock(SalonRepository.class);
        publicoServicio = mock(PublicoServicio.class);
        solicitudServicio = mock(SolicitudServicio.class);
        creditoIaServicio = mock(CreditoIaServicio.class);
        asistenteIA = mock(AsistenteIA.class);
        servicio = new ChatServicio(salonRepository, publicoServicio, solicitudServicio,
                creditoIaServicio, new BibliotecaPrompts(), asistenteIA,
                new LectorJsonIA(new ObjectMapper()));

        Salon salon = new Salon();
        salon.setId(1L);
        salon.setNombre("Barberia Central");
        salon.setSlug("barberia-central");
        salon.setDireccion("Calle 1 # 2-3");
        salon.setCiudad("Bogota");
        when(salonRepository.findBySlug("barberia-central")).thenReturn(Optional.of(salon));
        when(publicoServicio.textoHorario("barberia-central"))
                .thenReturn("Lunes a sabado de 8:00 a 19:00");
        when(publicoServicio.textoCatalogo("barberia-central"))
                .thenReturn("Corte - 20000");
    }

    @Test
    void respuestaNormalNoEscalaNiCreaSolicitud() {
        when(asistenteIA.completar(anyString(), anyString())).thenReturn(
                chatbot("{\"respuesta\":\"Buenos dias, si tenemos cupo\",\"escalar\":false}"));

        ChatRespuesta respuesta = servicio.responder("barberia-central", solicitud());

        assertEquals("Buenos dias, si tenemos cupo", respuesta.respuesta());
        assertFalse(respuesta.escalado());
        assertNull(respuesta.solicitudId());
        assertEquals("gemini", respuesta.factura().proveedor());
        verify(solicitudServicio, never()).crear(any(), anyString(), anyString(), anyString(), any());
        verify(creditoIaServicio).consumir(1L);
    }

    @Test
    void promesaProhibidaCambiaLaRespuestaYEscalaaSeguridad() {
        when(asistenteIA.completar(anyString(), anyString())).thenReturn(
                chatbot("{\"respuesta\":\"Le hago un descuento del 10 por ciento\",\"escalar\":false}"));
        when(solicitudServicio.crear(eq(1L), eq("Ana"), eq("3001112233"), anyString(),
                eq(MotivoSolicitud.REGLA_DE_SEGURIDAD))).thenReturn(77L);

        ChatRespuesta respuesta = servicio.responder("barberia-central", solicitud());

        assertEquals(RESPUESTA_SEGURA, respuesta.respuesta());
        assertTrue(respuesta.escalado());
        assertEquals(77L, respuesta.solicitudId());
        verify(solicitudServicio).crear(eq(1L), eq("Ana"), eq("3001112233"), anyString(),
                eq(MotivoSolicitud.REGLA_DE_SEGURIDAD));
    }

    @Test
    void escalamientoPorIaCreaSolicitudDePedido() {
        when(asistenteIA.completar(anyString(), anyString())).thenReturn(
                chatbot("{\"respuesta\":\"Un momento por favor\",\"escalar\":true}"));
        when(solicitudServicio.crear(eq(1L), eq("Ana"), eq("3001112233"), anyString(),
                eq(MotivoSolicitud.PEDIDO_POR_IA))).thenReturn(88L);

        ChatRespuesta respuesta = servicio.responder("barberia-central", solicitud());

        assertEquals("Un momento por favor", respuesta.respuesta());
        assertTrue(respuesta.escalado());
        assertEquals(88L, respuesta.solicitudId());
        verify(solicitudServicio).crear(eq(1L), eq("Ana"), eq("3001112233"), anyString(),
                eq(MotivoSolicitud.PEDIDO_POR_IA));
    }

    @Test
    void respuestaDeIaEnBlancoSeRechaza() {
        when(asistenteIA.completar(anyString(), anyString())).thenReturn(
                chatbot("{\"respuesta\":\"   \",\"escalar\":false}"));

        assertThrows(RespuestaIAInvalidaException.class,
                () -> servicio.responder("barberia-central", solicitud()));
    }

    @Test
    void sinCreditosNoLlamaALaIA() {
        doThrow(new PagoRequeridoException("Sin creditos de IA"))
                .when(creditoIaServicio).verificar(any());

        assertThrows(PagoRequeridoException.class,
                () -> servicio.responder("barberia-central", solicitud()));

        verify(asistenteIA, never()).completar(anyString(), anyString());
        verify(creditoIaServicio, never()).consumir(any());
    }

    @Test
    void salonInexistenteGenera404() {
        when(salonRepository.findBySlug("no-existe")).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> servicio.responder("no-existe", solicitud()));
        verify(creditoIaServicio, never()).verificar(any());
    }

    private static ChatSolicitud solicitud() {
        return new ChatSolicitud("Ana", "3001112233",
                List.of(new ChatSolicitud.Turno(ChatSolicitud.Rol.CLIENTE, "Tienen cupo hoy?")));
    }

    private static RespuestaIA chatbot(String texto) {
        return new RespuestaIA(texto, "gemini", "flash", 150, 35,
                new BigDecimal("0.0001"), 720L);
    }
}
