package com.devsenior.sillon.servicio.service;

import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.servicio.dto.RespuestaServicio;
import com.devsenior.sillon.servicio.dto.SolicitudServicio;
import com.devsenior.sillon.servicio.mapper.ServicioMapper;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.servicio.repository.ServicioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioServiceTest {

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private SalonRepository salonRepository;

    private ServicioService servicioService;

    @BeforeEach
    void configurar() {
        servicioService = new ServicioService(servicioRepository, salonRepository, new ServicioMapper());
    }

    @Test
    void crearServicioValidoDebeGuardarConActivoTruePorDefecto() {
        Salon salon = crearSalon(10L);
        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));
        when(servicioRepository.save(any(Servicio.class))).thenAnswer(inv -> {
            Servicio s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        SolicitudServicio solicitud = new SolicitudServicio("Corte", "Corte con tijera", 30, 35000, null);
        RespuestaServicio respuesta = servicioService.crear(10L, solicitud);

        assertEquals(1L, respuesta.id());
        assertEquals("Corte", respuesta.nombre());
        assertEquals(30, respuesta.duracionMinutos());
        assertEquals(35000, respuesta.precio());
        assertTrue(respuesta.activo());
        verify(servicioRepository).save(any(Servicio.class));
    }

    @Test
    void crearServicioEnSalonInexistenteDebeLanzar404() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        SolicitudServicio solicitud = new SolicitudServicio("Corte", null, 30, 35000, true);

        assertThrows(RecursoNoEncontradoException.class, () -> servicioService.crear(99L, solicitud));
        verify(servicioRepository, never()).save(any());
    }

    @Test
    void listarDebeDevolverSoloServiciosDelSalon() {
        Salon salon = crearSalon(10L);
        Servicio s1 = crearServicio(1L, salon, "Barba", 20, 20000, true);
        Servicio s2 = crearServicio(2L, salon, "Corte", 30, 35000, true);
        when(servicioRepository.findBySalonIdOrderByNombreAsc(10L)).thenReturn(List.of(s1, s2));

        List<RespuestaServicio> resultado = servicioService.listar(10L);

        assertEquals(2, resultado.size());
        assertEquals("Barba", resultado.get(0).nombre());
        assertEquals("Corte", resultado.get(1).nombre());
    }

    @Test
    void actualizarServicioPropioDebeGuardarYRetornarActualizado() {
        Salon salon = crearSalon(10L);
        Servicio existente = crearServicio(5L, salon, "Corte", 30, 35000, true);
        when(servicioRepository.findByIdAndSalonId(5L, 10L)).thenReturn(Optional.of(existente));
        when(servicioRepository.save(any(Servicio.class))).thenAnswer(inv -> inv.getArgument(0));

        SolicitudServicio solicitud = new SolicitudServicio("Corte Premium", "Incluye barba", 45, 50000, false);
        RespuestaServicio respuesta = servicioService.actualizar(10L, 5L, solicitud);

        assertEquals(5L, respuesta.id());
        assertEquals("Corte Premium", respuesta.nombre());
        assertEquals("Incluye barba", respuesta.descripcion());
        assertEquals(45, respuesta.duracionMinutos());
        assertEquals(50000, respuesta.precio());
        assertFalse(respuesta.activo());
        verify(servicioRepository).save(existente);
    }

    @Test
    void actualizarServicioDeOtroSalonOInexistenteDebeLanzar404() {
        when(servicioRepository.findByIdAndSalonId(5L, 20L)).thenReturn(Optional.empty());

        SolicitudServicio solicitud = new SolicitudServicio("Corte", null, 30, 35000, true);

        assertThrows(RecursoNoEncontradoException.class, () -> servicioService.actualizar(20L, 5L, solicitud));
        verify(servicioRepository, never()).save(any());
    }

    private Salon crearSalon(Long id) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("Barbería La Navaja");
        return salon;
    }

    private Servicio crearServicio(Long id, Salon salon, String nombre, int duracion, int precio, boolean activo) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setSalon(salon);
        servicio.setNombre(nombre);
        servicio.setDuracionMinutos(duracion);
        servicio.setPrecio(precio);
        servicio.setActivo(activo);
        return servicio;
    }
}
