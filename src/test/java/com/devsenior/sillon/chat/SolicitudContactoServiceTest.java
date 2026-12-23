package com.devsenior.sillon.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.chat.dto.SolicitudContactoResponse;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SolicitudContactoServiceTest {

    private static final Clock RELOJ_FIJO = Clock.fixed(
            Instant.parse("2026-12-02T15:00:00Z"),
            ZoneId.of("America/Bogota")
    );

    @Mock
    private SolicitudContactoRepository solicitudContactoRepository;

    @Mock
    private SalonRepository salonRepository;

    private SolicitudContactoService solicitudContactoService;

    @BeforeEach
    void setUp() {
        solicitudContactoService = new SolicitudContactoService(
                solicitudContactoRepository,
                salonRepository,
                new SolicitudContactoMapper(),
                RELOJ_FIJO
        );
    }

    @Test
    void creaSolicitudConEstadoPendienteYRecortaMensajesA2000Caracteres() {
        Salon salon = crearSalon(1L);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(solicitudContactoRepository.save(any(SolicitudContacto.class))).thenAnswer(inv -> {
            SolicitudContacto s = inv.getArgument(0);
            s.setId(10L);
            return s;
        });

        String largo = "a".repeat(2500);
        SolicitudContactoResponse respuesta = solicitudContactoService.crear(
                1L,
                " Carlos ",
                " 3001112233 ",
                largo,
                MotivoSolicitud.PEDIDO_POR_IA
        );

        assertEquals(10L, respuesta.id());
        assertEquals("Carlos", respuesta.clienteNombre());
        assertEquals("3001112233", respuesta.clienteContacto());
        assertEquals(2000, respuesta.mensajes().length());
        assertEquals(MotivoSolicitud.PEDIDO_POR_IA, respuesta.motivo());
        assertEquals(EstadoSolicitud.PENDIENTE, respuesta.estado());
        assertEquals(LocalDateTime.of(2026, 12, 2, 10, 0, 0), respuesta.fechaCreacion());
    }

    @Test
    void listaSolicitudesDelSalonOrdenadasDeMasRecienteAPrimera() {
        Salon salon = crearSalon(1L);
        SolicitudContacto reciente = crearSolicitud(20L, salon, EstadoSolicitud.PENDIENTE,
                LocalDateTime.of(2026, 12, 2, 11, 0));
        SolicitudContacto anterior = crearSolicitud(10L, salon, EstadoSolicitud.ATENDIDA,
                LocalDateTime.of(2026, 12, 2, 9, 0));

        when(solicitudContactoRepository.findBySalonIdOrderByFechaCreacionDescIdDesc(1L))
                .thenReturn(List.of(reciente, anterior));

        List<SolicitudContactoResponse> resultado = solicitudContactoService.listarPorSalon(1L);

        assertEquals(2, resultado.size());
        assertEquals(20L, resultado.get(0).id());
        assertEquals(10L, resultado.get(1).id());
        verify(solicitudContactoRepository).findBySalonIdOrderByFechaCreacionDescIdDesc(1L);
    }

    @Test
    void marcaSolicitudPendienteComoAtendida() {
        Salon salon = crearSalon(1L);
        SolicitudContacto solicitud = crearSolicitud(15L, salon, EstadoSolicitud.PENDIENTE,
                LocalDateTime.of(2026, 12, 2, 10, 0));
        when(solicitudContactoRepository.findByIdAndSalonId(15L, 1L)).thenReturn(Optional.of(solicitud));
        when(solicitudContactoRepository.save(any(SolicitudContacto.class))).thenAnswer(inv -> inv.getArgument(0));

        SolicitudContactoResponse respuesta = solicitudContactoService.marcarAtendida(1L, 15L);

        assertEquals(15L, respuesta.id());
        assertEquals(EstadoSolicitud.ATENDIDA, respuesta.estado());
        verify(solicitudContactoRepository).save(solicitud);
    }

    @Test
    void lanza409SiSolicitudYaEstabaAtendida() {
        Salon salon = crearSalon(1L);
        SolicitudContacto solicitud = crearSolicitud(15L, salon, EstadoSolicitud.ATENDIDA,
                LocalDateTime.of(2026, 12, 2, 10, 0));
        when(solicitudContactoRepository.findByIdAndSalonId(15L, 1L)).thenReturn(Optional.of(solicitud));

        assertThrows(ConflictoException.class, () -> solicitudContactoService.marcarAtendida(1L, 15L));
        verify(solicitudContactoRepository, never()).save(any());
    }

    @Test
    void lanza404SiSolicitudNoExisteOEsDeOtroSalon() {
        when(solicitudContactoRepository.findByIdAndSalonId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> solicitudContactoService.marcarAtendida(1L, 99L));
        verify(solicitudContactoRepository, never()).save(any());
    }

    private Salon crearSalon(Long id) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("Barbería La Navaja");
        return salon;
    }

    private SolicitudContacto crearSolicitud(Long id, Salon salon, EstadoSolicitud estado, LocalDateTime fecha) {
        SolicitudContacto solicitud = new SolicitudContacto();
        solicitud.setId(id);
        solicitud.setSalon(salon);
        solicitud.setClienteNombre("Luis");
        solicitud.setClienteContacto("3001112233");
        solicitud.setMensajes("Quiero agendar cita");
        solicitud.setMotivo(MotivoSolicitud.PEDIDO_POR_IA);
        solicitud.setEstado(estado);
        solicitud.setFechaCreacion(fecha);
        return solicitud;
    }
}
