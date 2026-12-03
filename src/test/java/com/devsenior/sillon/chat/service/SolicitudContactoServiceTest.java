package com.devsenior.sillon.chat.service;

import com.devsenior.sillon.chat.dto.RespuestaSolicitudContacto;
import com.devsenior.sillon.chat.model.EstadoSolicitudContacto;
import com.devsenior.sillon.chat.model.MotivoEscalamiento;
import com.devsenior.sillon.chat.model.SolicitudContacto;
import com.devsenior.sillon.chat.repository.SolicitudContactoRepository;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.Salon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SolicitudContactoServiceTest {

    @Mock
    private SolicitudContactoRepository solicitudContactoRepository;

    private SolicitudContactoService solicitudContactoService;

    @BeforeEach
    void configurar() {
        solicitudContactoService = new SolicitudContactoService(solicitudContactoRepository);
    }

    @Test
    void listarPorSalonDebeRetornarSolicitudesOrdenadasMasRecientesPrimero() {
        SolicitudContacto reciente = crearSolicitud(2L, 10L, EstadoSolicitudContacto.PENDIENTE,
                LocalDateTime.of(2026, 10, 20, 11, 0));
        SolicitudContacto anterior = crearSolicitud(1L, 10L, EstadoSolicitudContacto.ATENDIDA,
                LocalDateTime.of(2026, 10, 20, 9, 0));

        when(solicitudContactoRepository.findBySalonIdOrderByFechaCreacionDesc(10L))
                .thenReturn(List.of(reciente, anterior));

        List<RespuestaSolicitudContacto> resultado = solicitudContactoService.listarPorSalon(10L);

        assertEquals(2, resultado.size());
        assertEquals(2L, resultado.get(0).id());
        assertEquals(1L, resultado.get(1).id());
        assertEquals(EstadoSolicitudContacto.PENDIENTE, resultado.get(0).estado());
        assertEquals(MotivoEscalamiento.PEDIDO_POR_IA, resultado.get(0).motivo());
    }

    @Test
    void marcarAtendidaDebeCambiarEstadoDePendienteAAtendida() {
        SolicitudContacto pendiente = crearSolicitud(5L, 10L, EstadoSolicitudContacto.PENDIENTE,
                LocalDateTime.of(2026, 10, 20, 10, 0));
        when(solicitudContactoRepository.findByIdAndSalonId(5L, 10L)).thenReturn(Optional.of(pendiente));
        when(solicitudContactoRepository.save(pendiente)).thenReturn(pendiente);

        RespuestaSolicitudContacto respuesta = solicitudContactoService.marcarAtendida(10L, 5L);

        assertEquals(EstadoSolicitudContacto.ATENDIDA, respuesta.estado());
        verify(solicitudContactoRepository).save(pendiente);
    }

    @Test
    void marcarAtendidaDeOtroSalonOInexistenteDebeLanzar404() {
        when(solicitudContactoRepository.findByIdAndSalonId(99L, 10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> solicitudContactoService.marcarAtendida(10L, 99L));
        verify(solicitudContactoRepository, never()).save(any());
    }

    @Test
    void marcarAtendidaCuandoYaEstaAtendidaDebeLanzar409() {
        SolicitudContacto atendida = crearSolicitud(6L, 10L, EstadoSolicitudContacto.ATENDIDA,
                LocalDateTime.of(2026, 10, 20, 10, 0));
        when(solicitudContactoRepository.findByIdAndSalonId(6L, 10L)).thenReturn(Optional.of(atendida));

        assertThrows(ReglaDeNegocioException.class,
                () -> solicitudContactoService.marcarAtendida(10L, 6L));
        verify(solicitudContactoRepository, never()).save(any());
    }

    private SolicitudContacto crearSolicitud(
            Long id,
            Long salonId,
            EstadoSolicitudContacto estado,
            LocalDateTime fechaCreacion
    ) {
        Salon salon = new Salon();
        salon.setId(salonId);

        SolicitudContacto solicitud = new SolicitudContacto();
        solicitud.setId(id);
        solicitud.setSalon(salon);
        solicitud.setClienteNombre("Laura Ruiz");
        solicitud.setClienteContacto("3001112233");
        solicitud.setMensajes("Quiero reservar para el sábado");
        solicitud.setMotivo(MotivoEscalamiento.PEDIDO_POR_IA);
        solicitud.setEstado(estado);
        solicitud.setFechaCreacion(fechaCreacion);
        return solicitud;
    }
}
