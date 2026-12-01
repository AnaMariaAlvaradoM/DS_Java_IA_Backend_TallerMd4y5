package com.devsenior.sillon.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.dto.ServicioRequest;
import com.devsenior.sillon.servicio.dto.ServicioResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ServicioServiceTest {

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private SalonRepository salonRepository;

    private ServicioService servicioService;

    @BeforeEach
    void setUp() {
        servicioService = new ServicioService(servicioRepository, salonRepository, new ServicioMapper());
    }

    @Test
    void creaServicioConActivoPorDefectoTrueCuandoEsNull() {
        Salon salon = crearSalon(1L);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.save(any(Servicio.class))).thenAnswer(inv -> {
            Servicio s = inv.getArgument(0);
            s.setId(10L);
            return s;
        });

        ServicioRequest request = new ServicioRequest("  Corte clásico  ", "  Con tijera  ", 30, 35000, null);

        ServicioResponse respuesta = servicioService.crear(1L, request);

        ArgumentCaptor<Servicio> captor = ArgumentCaptor.forClass(Servicio.class);
        verify(servicioRepository).save(captor.capture());
        Servicio guardado = captor.getValue();

        assertEquals("Corte clásico", guardado.getNombre());
        assertEquals("Con tijera", guardado.getDescripcion());
        assertEquals(30, guardado.getDuracionMinutos());
        assertEquals(35000, guardado.getPrecio());
        assertTrue(guardado.isActivo());
        assertEquals(salon, guardado.getSalon());

        assertEquals(10L, respuesta.id());
        assertTrue(respuesta.activo());
    }

    @Test
    void lanza404AlCrearServicioSiSalonNoExiste() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        ServicioRequest request = new ServicioRequest("Corte", null, 30, 25000, true);

        assertThrows(RecursoNoEncontradoException.class, () -> servicioService.crear(99L, request));
        verify(servicioRepository, never()).save(any());
    }

    @Test
    void listaServiciosDelSalon() {
        Salon salon = crearSalon(1L);
        Servicio s1 = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Servicio s2 = crearServicio(11L, "Barba", 20, 20000, false, salon);
        when(servicioRepository.findBySalonId(1L)).thenReturn(List.of(s1, s2));

        List<ServicioResponse> resultado = servicioService.listar(1L);

        assertEquals(2, resultado.size());
        assertEquals("Corte", resultado.get(0).nombre());
        assertTrue(resultado.get(0).activo());
        assertEquals("Barba", resultado.get(1).nombre());
        assertFalse(resultado.get(1).activo());
        verify(servicioRepository).findBySalonId(1L);
    }

    @Test
    void actualizaServicioDelPropioSalon() {
        Salon salon = crearSalon(1L);
        Servicio existente = crearServicio(10L, "Corte", 30, 30000, false, salon);
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(existente));
        when(servicioRepository.save(any(Servicio.class))).thenAnswer(inv -> inv.getArgument(0));

        ServicioRequest request = new ServicioRequest("Corte premium", "Incluye lavado", 45, 45000, null);

        ServicioResponse respuesta = servicioService.actualizar(1L, 10L, request);

        assertEquals(10L, respuesta.id());
        assertEquals("Corte premium", respuesta.nombre());
        assertEquals("Incluye lavado", respuesta.descripcion());
        assertEquals(45, respuesta.duracionMinutos());
        assertEquals(45000, respuesta.precio());
        assertTrue(respuesta.activo());
        verify(servicioRepository).save(existente);
    }

    @Test
    void lanza404AlActualizarServicioDeOtroSalon() {
        when(servicioRepository.findByIdAndSalonId(10L, 2L)).thenReturn(Optional.empty());

        ServicioRequest request = new ServicioRequest("Corte", null, 30, 35000, true);

        assertThrows(RecursoNoEncontradoException.class, () -> servicioService.actualizar(2L, 10L, request));
        verify(servicioRepository, never()).save(any());
    }

    private Salon crearSalon(Long id) {
        Salon salon = new Salon();
        salon.setId(id);
        return salon;
    }

    private Servicio crearServicio(Long id, String nombre, int duracion, int precio, boolean activo, Salon salon) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setNombre(nombre);
        servicio.setDuracionMinutos(duracion);
        servicio.setPrecio(precio);
        servicio.setActivo(activo);
        servicio.setSalon(salon);
        return servicio;
    }
}
