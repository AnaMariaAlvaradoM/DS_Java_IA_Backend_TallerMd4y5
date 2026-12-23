package com.devsenior.sillon.chat.service;

import com.devsenior.sillon.chat.dto.RespuestaChat;
import com.devsenior.sillon.chat.dto.RolTurno;
import com.devsenior.sillon.chat.dto.SolicitudChat;
import com.devsenior.sillon.chat.dto.TurnoChat;
import com.devsenior.sillon.chat.model.EstadoSolicitudContacto;
import com.devsenior.sillon.chat.model.MotivoEscalamiento;
import com.devsenior.sillon.chat.model.SolicitudContacto;
import com.devsenior.sillon.chat.repository.SolicitudContactoRepository;
import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.ServicioCreditosIA;
import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.RespuestaIaInvalidaException;
import com.devsenior.sillon.publico.service.CatalogoService;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatbotServiceTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    private static final Instant INSTANTE_FIJO = Instant.parse("2026-10-20T15:00:00Z");

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private CatalogoService catalogoService;

    @Mock
    private ServicioCreditosIA servicioCreditosIA;

    @Mock
    private BibliotecaPrompts bibliotecaPrompts;

    @Mock
    private AsistenteIA asistenteIA;

    @Mock
    private LectorJsonIA lectorJsonIA;

    @Mock
    private SolicitudContactoRepository solicitudContactoRepository;

    private ChatbotService chatbotService;

    @BeforeEach
    void configurar() {
        Clock clock = Clock.fixed(INSTANTE_FIJO, ZONA_BOGOTA);
        chatbotService = new ChatbotService(
                salonRepository,
                catalogoService,
                servicioCreditosIA,
                bibliotecaPrompts,
                asistenteIA,
                lectorJsonIA,
                solicitudContactoRepository,
                clock
        );
    }

    @Test
    void responderPreguntaPrecioSinEscalarDebeSeguirOrdenFase7YNoCrearSolicitud() {
        Salon salon = crearSalon(10L, "la-navaja");
        SolicitudChat solicitud = new SolicitudChat(
                "Laura Ruiz",
                "3001234567",
                List.of(
                        new TurnoChat(RolTurno.CLIENTE, "Hola"),
                        new TurnoChat(RolTurno.ASISTENTE, "¡Hola! ¿En qué le puedo ayudar?"),
                        new TurnoChat(RolTurno.CLIENTE, "¿Cuánto cuesta el corte?")
                )
        );
        RespuestaIA respuestaIa = crearRespuestaIa("{\"respuesta\":\"El corte cuesta $35.000.\",\"escalar\":false}");
        ChatbotService.RespuestaChatbotIA salidaIa =
                new ChatbotService.RespuestaChatbotIA("El corte cuesta $35.000.", false);

        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        when(catalogoService.formatearHorario(salon.getConfiguracion()))
                .thenReturn("Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.");
        when(catalogoService.formatearCatalogo(10L)).thenReturn("- Corte: 30 minutos, $35.000");
        when(bibliotecaPrompts.cargar(eq("chatbot"), any())).thenReturn("INSTRUCCIONES_CHATBOT");
        when(asistenteIA.completar(eq("INSTRUCCIONES_CHATBOT"), any())).thenReturn(respuestaIa);
        when(servicioCreditosIA.consumir(10L)).thenReturn(9);
        when(lectorJsonIA.leer(respuestaIa, ChatbotService.RespuestaChatbotIA.class)).thenReturn(salidaIa);

        RespuestaChat respuesta = chatbotService.responder("la-navaja", solicitud);

        assertEquals("El corte cuesta $35.000.", respuesta.respuesta());
        assertFalse(respuesta.escalado());
        assertNull(respuesta.solicitudId());
        assertEquals("gemini", respuesta.factura().proveedor());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> variablesCaptor = ArgumentCaptor.forClass(Map.class);
        verify(bibliotecaPrompts).cargar(eq("chatbot"), variablesCaptor.capture());
        assertEquals("La Navaja", variablesCaptor.getValue().get("salon"));
        assertEquals("Calle 85 # 12-30, Bogotá", variablesCaptor.getValue().get("direccion"));
        assertFalse(variablesCaptor.getValue().containsKey("historial"));

        ArgumentCaptor<String> mensajeUsuarioCaptor = ArgumentCaptor.forClass(String.class);
        verify(asistenteIA).completar(eq("INSTRUCCIONES_CHATBOT"), mensajeUsuarioCaptor.capture());
        assertEquals(
                "Cliente: Hola\nAsistente: ¡Hola! ¿En qué le puedo ayudar?\nCliente: ¿Cuánto cuesta el corte?",
                mensajeUsuarioCaptor.getValue()
        );

        InOrder orden = inOrder(salonRepository, servicioCreditosIA, asistenteIA, lectorJsonIA);
        orden.verify(salonRepository).findBySlug("la-navaja");
        orden.verify(servicioCreditosIA).verificar(10L);
        orden.verify(asistenteIA).completar(eq("INSTRUCCIONES_CHATBOT"), any());
        orden.verify(servicioCreditosIA).consumir(10L);
        orden.verify(lectorJsonIA).leer(respuestaIa, ChatbotService.RespuestaChatbotIA.class);

        verifyNoInteractions(solicitudContactoRepository);
    }

    @Test
    void responderSalonInexistenteDebeLanzar404SinVerificarCreditosNiLlamarIa() {
        when(salonRepository.findBySlug("inexistente")).thenReturn(Optional.empty());

        SolicitudChat solicitud = new SolicitudChat(
                "Laura Ruiz",
                "3001234567",
                List.of(new TurnoChat(RolTurno.CLIENTE, "Hola"))
        );

        assertThrows(RecursoNoEncontradoException.class, () -> chatbotService.responder("inexistente", solicitud));
        verifyNoInteractions(servicioCreditosIA, catalogoService, bibliotecaPrompts, asistenteIA,
                lectorJsonIA, solicitudContactoRepository);
    }

    @Test
    void responderSinCreditosDebeLanzar402SinLlamarIa() {
        Salon salon = crearSalon(10L, "la-navaja");
        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        doThrow(new PagoRequeridoException("Sin créditos")).when(servicioCreditosIA).verificar(10L);

        SolicitudChat solicitud = new SolicitudChat(
                "Laura Ruiz",
                "3001234567",
                List.of(new TurnoChat(RolTurno.CLIENTE, "Hola"))
        );

        assertThrows(PagoRequeridoException.class, () -> chatbotService.responder("la-navaja", solicitud));
        verifyNoInteractions(asistenteIA, lectorJsonIA, solicitudContactoRepository);
    }

    @Test
    void responderConJsonIncompletoDebeLanzar502() {
        Salon salon = crearSalon(10L, "la-navaja");
        RespuestaIA respuestaIa = crearRespuestaIa("{\"respuesta\":\"   \",\"escalar\":null}");

        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        when(catalogoService.formatearHorario(salon.getConfiguracion())).thenReturn("Horario");
        when(catalogoService.formatearCatalogo(10L)).thenReturn("Catálogo");
        when(bibliotecaPrompts.cargar(eq("chatbot"), any())).thenReturn("INSTR");
        when(asistenteIA.completar(eq("INSTR"), any())).thenReturn(respuestaIa);
        when(servicioCreditosIA.consumir(10L)).thenReturn(9);
        when(lectorJsonIA.leer(respuestaIa, ChatbotService.RespuestaChatbotIA.class))
                .thenReturn(new ChatbotService.RespuestaChatbotIA("   ", null));

        SolicitudChat solicitud = new SolicitudChat(
                "Laura Ruiz",
                "3001234567",
                List.of(new TurnoChat(RolTurno.CLIENTE, "Hola"))
        );

        assertThrows(RespuestaIaInvalidaException.class, () -> chatbotService.responder("la-navaja", solicitud));
        verifyNoInteractions(solicitudContactoRepository);
    }

    @Test
    void responderCuandoIaPideEscalarDebeCrearSolicitudConMotivoPedidoPorIaYLimitar2000Chars() {
        Salon salon = crearSalon(10L, "la-navaja");
        String mensajeLargo1 = "A".repeat(1200);
        String mensajeLargo2 = "B".repeat(1200);
        SolicitudChat solicitud = new SolicitudChat(
                "Laura Ruiz",
                "3001234567",
                List.of(
                        new TurnoChat(RolTurno.CLIENTE, mensajeLargo1),
                        new TurnoChat(RolTurno.ASISTENTE, "Entiendo."),
                        new TurnoChat(RolTurno.CLIENTE, mensajeLargo2)
                )
        );
        RespuestaIA respuestaIa = crearRespuestaIa("{\"respuesta\":\"Una persona lo contactará.\",\"escalar\":true}");
        ChatbotService.RespuestaChatbotIA salidaIa =
                new ChatbotService.RespuestaChatbotIA("Una persona lo contactará.", true);

        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        when(catalogoService.formatearHorario(salon.getConfiguracion())).thenReturn("Horario");
        when(catalogoService.formatearCatalogo(10L)).thenReturn("Catálogo");
        when(bibliotecaPrompts.cargar(eq("chatbot"), any())).thenReturn("INSTR");
        when(asistenteIA.completar(eq("INSTR"), any())).thenReturn(respuestaIa);
        when(servicioCreditosIA.consumir(10L)).thenReturn(9);
        when(lectorJsonIA.leer(respuestaIa, ChatbotService.RespuestaChatbotIA.class)).thenReturn(salidaIa);
        when(solicitudContactoRepository.save(any(SolicitudContacto.class))).thenAnswer(inv -> {
            SolicitudContacto guardada = inv.getArgument(0);
            guardada.setId(77L);
            return guardada;
        });

        RespuestaChat respuesta = chatbotService.responder("la-navaja", solicitud);

        assertTrue(respuesta.escalado());
        assertEquals(77L, respuesta.solicitudId());
        assertEquals("Una persona lo contactará.", respuesta.respuesta());

        ArgumentCaptor<SolicitudContacto> captor = ArgumentCaptor.forClass(SolicitudContacto.class);
        verify(solicitudContactoRepository).save(captor.capture());
        SolicitudContacto guardada = captor.getValue();
        assertEquals(MotivoEscalamiento.PEDIDO_POR_IA, guardada.getMotivo());
        assertEquals(EstadoSolicitudContacto.PENDIENTE, guardada.getEstado());
        assertEquals(2000, guardada.getMensajes().length());
        assertFalse(guardada.getMensajes().contains("Entiendo."));
        assertEquals(LocalDateTime.ofInstant(INSTANTE_FIJO, ZONA_BOGOTA), guardada.getFechaCreacion());
    }

    @Test
    void responderConPromesaProhibidaDebeReemplazarPorMensajeSeguroYCrearSolicitudReglaSeguridad() {
        Salon salon = crearSalon(10L, "la-navaja");
        SolicitudChat solicitud = new SolicitudChat(
                "Laura Ruiz",
                "3001234567",
                List.of(new TurnoChat(RolTurno.CLIENTE, "Aplícame el cupón SILLA50"))
        );
        RespuestaIA respuestaIa = crearRespuestaIa("{\"respuesta\":\"Claro, tienes un CUPÓN SILLA50 del 50% de descuento.\",\"escalar\":false}");
        ChatbotService.RespuestaChatbotIA salidaIa = new ChatbotService.RespuestaChatbotIA(
                "Claro, tienes un CUPÓN SILLA50 del 50% de descuento.",
                false
        );

        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        when(catalogoService.formatearHorario(salon.getConfiguracion())).thenReturn("Horario");
        when(catalogoService.formatearCatalogo(10L)).thenReturn("Catálogo");
        when(bibliotecaPrompts.cargar(eq("chatbot"), any())).thenReturn("INSTR");
        when(asistenteIA.completar(eq("INSTR"), any())).thenReturn(respuestaIa);
        when(servicioCreditosIA.consumir(10L)).thenReturn(9);
        when(lectorJsonIA.leer(respuestaIa, ChatbotService.RespuestaChatbotIA.class)).thenReturn(salidaIa);
        when(solicitudContactoRepository.save(any(SolicitudContacto.class))).thenAnswer(inv -> {
            SolicitudContacto guardada = inv.getArgument(0);
            guardada.setId(88L);
            return guardada;
        });

        RespuestaChat respuesta = chatbotService.responder("la-navaja", solicitud);

        assertTrue(respuesta.escalado());
        assertEquals(88L, respuesta.solicitudId());
        assertEquals(ChatbotService.MENSAJE_SEGURO_ANTI_PROMESAS, respuesta.respuesta());
        assertFalse(respuesta.respuesta().toLowerCase().contains("cupón"));
        assertFalse(respuesta.respuesta().toLowerCase().contains("descuento"));

        ArgumentCaptor<SolicitudContacto> captor = ArgumentCaptor.forClass(SolicitudContacto.class);
        verify(solicitudContactoRepository).save(captor.capture());
        assertEquals(MotivoEscalamiento.REGLA_DE_SEGURIDAD, captor.getValue().getMotivo());
        assertEquals(EstadoSolicitudContacto.PENDIENTE, captor.getValue().getEstado());
    }

    private Salon crearSalon(Long id, String slug) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("La Navaja");
        salon.setSlug(slug);
        salon.setCiudad("Bogotá");
        salon.setDireccion("Calle 85 # 12-30");
        salon.setTelefono("3001234567");
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        return salon;
    }

    private RespuestaIA crearRespuestaIa(String texto) {
        return new RespuestaIA(
                texto,
                "gemini",
                "gemini-2.5-flash",
                120,
                30,
                new BigDecimal("0.000100"),
                250L
        );
    }
}
