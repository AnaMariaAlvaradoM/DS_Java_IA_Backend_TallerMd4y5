package com.devsenior.sillon.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SolicitudServiceTest {

    private static final LocalDateTime CREACION = LocalDateTime.of(2026, 10, 20, 10, 30);

    @Mock
    private SolicitudContactoRepository solicitudRepository;

    @Mock
    private SalonRepository salonRepository;

    private SolicitudService solicitudService;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-10-20T15:30:00Z"), ZoneId.of("America/Bogota"));
        solicitudService = new SolicitudService(solicitudRepository, salonRepository, reloj);
    }

    @Test
    void listaLasSolicitudesDelSalon() {
        SolicitudContacto solicitud = solicitud("Juliana", MotivoSolicitud.PEDIDO_POR_IA,
                EstadoSolicitud.PENDIENTE);
        ReflectionTestUtils.setField(solicitud, "id", 3L);
        when(solicitudRepository.findBySalonIdOrderByFechaCreacionDescIdDesc(1L))
                .thenReturn(List.of(solicitud));

        List<SolicitudResponse> respuesta = solicitudService.listar(1L);

        assertEquals(1, respuesta.size());
        assertEquals(3L, respuesta.get(0).id());
        assertEquals("Juliana", respuesta.get(0).clienteNombre());
        assertEquals("315 444 5566", respuesta.get(0).clienteContacto());
        assertEquals("Quiero reservar", respuesta.get(0).mensajes());
        assertEquals(MotivoSolicitud.PEDIDO_POR_IA, respuesta.get(0).motivo());
        assertEquals(EstadoSolicitud.PENDIENTE, respuesta.get(0).estado());
        assertEquals(CREACION, respuesta.get(0).fechaCreacion());
    }

    @Test
    void marcaUnaSolicitudComoAtendida() {
        SolicitudContacto solicitud = solicitud("Juliana", MotivoSolicitud.PEDIDO_POR_IA,
                EstadoSolicitud.PENDIENTE);
        ReflectionTestUtils.setField(solicitud, "id", 5L);
        when(solicitudRepository.findByIdAndSalonId(5L, 1L)).thenReturn(Optional.of(solicitud));
        when(solicitudRepository.saveAndFlush(solicitud)).thenReturn(solicitud);

        SolicitudResponse respuesta = solicitudService.marcarAtendida(1L, 5L);

        assertEquals(5L, respuesta.id());
        assertEquals(EstadoSolicitud.ATENDIDA, respuesta.estado());
        verify(solicitudRepository).saveAndFlush(solicitud);
    }

    @Test
    void noAtiendeDosVecesLaMismaSolicitud() {
        SolicitudContacto solicitud = solicitud("Juliana", MotivoSolicitud.PEDIDO_POR_IA,
                EstadoSolicitud.ATENDIDA);
        when(solicitudRepository.findByIdAndSalonId(5L, 1L)).thenReturn(Optional.of(solicitud));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> solicitudService.marcarAtendida(1L, 5L));

        assertEquals(409, ex.getCodigo());
        verify(solicitudRepository, never()).saveAndFlush(any());
    }

    @Test
    void noEncuentraSolicitudesDeOtroSalon() {
        when(solicitudRepository.findByIdAndSalonId(5L, 1L)).thenReturn(Optional.empty());

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> solicitudService.marcarAtendida(1L, 5L));

        assertEquals(404, ex.getCodigo());
        verify(solicitudRepository, never()).saveAndFlush(any());
    }

    @Test
    void creaLaSolicitudConFechaDelRelojYRecortaLosMensajes() {
        Salon salon = salon();
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(solicitudRepository.saveAndFlush(any(SolicitudContacto.class))).thenAnswer(invocacion -> {
            SolicitudContacto solicitud = invocacion.getArgument(0);
            ReflectionTestUtils.setField(solicitud, "id", 9L);
            return solicitud;
        });

        Long id = solicitudService.crear(1L, "  Juliana  ", " 315 444 5566 ",
                "x".repeat(2500), MotivoSolicitud.REGLA_DE_SEGURIDAD);

        assertEquals(9L, id);
        ArgumentCaptor<SolicitudContacto> captor = ArgumentCaptor.forClass(SolicitudContacto.class);
        verify(solicitudRepository).saveAndFlush(captor.capture());
        SolicitudContacto guardada = captor.getValue();
        assertEquals("Juliana", guardada.getClienteNombre());
        assertEquals("315 444 5566", guardada.getClienteContacto());
        assertEquals(2000, guardada.getMensajes().length());
        assertEquals(MotivoSolicitud.REGLA_DE_SEGURIDAD, guardada.getMotivo());
        assertEquals(EstadoSolicitud.PENDIENTE, guardada.getEstado());
        assertEquals(CREACION, guardada.getFechaCreacion());
    }

    @Test
    void noCreaSolicitudesParaUnSalonInexistente() {
        when(salonRepository.findById(1L)).thenReturn(Optional.empty());

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> solicitudService.crear(1L, "Juliana", "315 444 5566", "Hola",
                        MotivoSolicitud.PEDIDO_POR_IA));

        assertEquals(404, ex.getCodigo());
        verify(solicitudRepository, never()).saveAndFlush(any());
    }

    private SolicitudContacto solicitud(String nombre, MotivoSolicitud motivo, EstadoSolicitud estado) {
        return new SolicitudContacto(salon(), nombre, "315 444 5566", "Quiero reservar",
                motivo, estado, CREACION);
    }

    private Salon salon() {
        Salon salon = mock(Salon.class);
        when(salon.getId()).thenReturn(1L);
        return salon;
    }
}
