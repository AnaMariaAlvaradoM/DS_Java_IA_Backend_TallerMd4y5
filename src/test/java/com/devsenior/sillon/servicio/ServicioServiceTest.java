package com.devsenior.sillon.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@ExtendWith(MockitoExtension.class)
class ServicioServiceTest {

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private ServicioRepository servicioRepository;

    private ServicioService servicioService;

    @BeforeEach
    void setUp() {
        servicioService = new ServicioService(salonRepository, servicioRepository, new ServicioMapper());
    }

    @Test
    void creaServicioConActivoPorDefectoYTextoNormalizado() {
        Salon salon = salon();
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.saveAndFlush(any(Servicio.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        ServicioResponse respuesta = servicioService.crear(1L,
                new ServicioRequest("  Corte clásico  ", "  Corte con tijera  ", 45, 35000, null));

        ArgumentCaptor<Servicio> captor = ArgumentCaptor.forClass(Servicio.class);
        verify(servicioRepository).saveAndFlush(captor.capture());
        Servicio guardado = captor.getValue();
        assertSame(salon, guardado.getSalon());
        assertEquals("Corte clásico", guardado.getNombre());
        assertEquals("Corte con tijera", guardado.getDescripcion());
        assertEquals(45, guardado.getDuracionMinutos());
        assertEquals(35000, guardado.getPrecio());
        assertTrue(guardado.isActivo());
        assertEquals("Corte clásico", respuesta.nombre());
        assertTrue(respuesta.activo());
    }

    @Test
    void listaServiciosDelSalon() {
        when(servicioRepository.findBySalonIdOrderByNombreAsc(1L))
                .thenReturn(List.of(servicio("Corte", 45, 35000), servicio("Barba", 30, 20000)));

        List<ServicioResponse> respuesta = servicioService.listar(1L);

        assertEquals(2, respuesta.size());
        assertEquals("Corte", respuesta.get(0).nombre());
        assertEquals("Barba", respuesta.get(1).nombre());
        verify(servicioRepository).findBySalonIdOrderByNombreAsc(1L);
    }

    @Test
    void actualizaServicioDelMismoSalon() {
        Servicio servicio = servicio("Corte", 45, 35000);
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));

        ServicioResponse respuesta = servicioService.actualizar(1L, 10L,
                new ServicioRequest("Arreglo de barba", "  ", 30, 20000, false));

        assertEquals("Arreglo de barba", servicio.getNombre());
        assertNull(servicio.getDescripcion());
        assertEquals(30, servicio.getDuracionMinutos());
        assertEquals(20000, servicio.getPrecio());
        assertFalse(servicio.isActivo());
        assertFalse(respuesta.activo());
        verify(servicioRepository).saveAndFlush(servicio);
    }

    @Test
    void responde404SiElServicioEsDeOtroSalon() {
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.empty());

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> servicioService.actualizar(1L, 10L,
                        new ServicioRequest("Corte", null, 45, 35000, true)));

        assertEquals(404, ex.getCodigo());
        verify(servicioRepository, never()).saveAndFlush(any(Servicio.class));
    }

    private Salon salon() {
        return new Salon("Barbería", "barberia", "Bogotá", "Calle 1", "3001234567",
                Plan.GRATIS, 10, ConfiguracionSalon.porDefecto(),
                LocalDateTime.of(2026, 10, 20, 10, 30, 0));
    }

    private Servicio servicio(String nombre, int duracionMinutos, int precio) {
        return new Servicio(salon(), nombre, null, duracionMinutos, precio, true);
    }
}
