package com.devsenior.sillon.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;

@ExtendWith(MockitoExtension.class)
class SalonServiceTest {

    @Mock
    private SalonRepository salonRepository;

    private SalonService salonService;

    @BeforeEach
    void setUp() {
        salonService = new SalonService(salonRepository, new SalonMapper());
    }

    @Test
    void obtieneElSalonDelUsuario() {
        Salon salon = salon();
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        SalonResponse respuesta = salonService.obtener(1L);

        assertEquals("Barbería", respuesta.nombre());
        assertEquals(Plan.GRATIS, respuesta.plan());
        assertEquals(10, respuesta.creditosIa());
        assertEquals(LocalTime.of(8, 0), respuesta.configuracion().horaApertura());
    }

    @Test
    void responde404SiElSalonNoExiste() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> salonService.obtener(99L));

        assertEquals(404, ex.getCodigo());
    }

    @Test
    void listaTodosLosSalonesParaAdministracion() {
        Salon barberia = salon();
        Salon spa = new Salon("Spa", "spa", "Medellín", "Calle 2", "3007654321",
                Plan.PRO, 500, ConfiguracionSalon.porDefecto(),
                LocalDateTime.of(2026, 10, 21, 9, 0));
        when(salonRepository.findAllByOrderByIdAsc()).thenReturn(List.of(barberia, spa));

        List<SalonResponse> respuesta = salonService.listarTodos();

        assertEquals(2, respuesta.size());
        assertEquals("Barbería", respuesta.get(0).nombre());
        assertEquals("Spa", respuesta.get(1).nombre());
        assertEquals(Plan.PRO, respuesta.get(1).plan());
    }

    @Test
    void rechazaConfiguracionConAperturaNoAnteriorAlCierre() {
        Salon salon = salon();
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        ConfiguracionSalonRequest request = new ConfiguracionSalonRequest(
                LocalTime.of(20, 0), LocalTime.of(8, 0), true, 30);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> salonService.actualizarConfiguracion(1L, request));

        assertEquals(409, ex.getCodigo());
        verify(salonRepository, never()).saveAndFlush(any(Salon.class));
    }

    @Test
    void actualizaLaConfiguracionDelSalon() {
        Salon salon = salon();
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        ConfiguracionSalonRequest request = new ConfiguracionSalonRequest(
                LocalTime.of(9, 0), LocalTime.of(20, 0), true, 45);

        SalonResponse respuesta = salonService.actualizarConfiguracion(1L, request);

        assertEquals(LocalTime.of(9, 0), salon.getConfiguracion().getHoraApertura());
        assertEquals(LocalTime.of(20, 0), salon.getConfiguracion().getHoraCierre());
        assertTrue(salon.getConfiguracion().isAbreDomingos());
        assertEquals(45, salon.getConfiguracion().getIntervaloMinutos());
        assertEquals(LocalTime.of(9, 0), respuesta.configuracion().horaApertura());
        assertEquals(45, respuesta.configuracion().intervaloMinutos());
        verify(salonRepository).saveAndFlush(salon);
    }

    private Salon salon() {
        return new Salon("Barbería", "barberia", "Bogotá", "Calle 1", "3001234567",
                Plan.GRATIS, 10, ConfiguracionSalon.porDefecto(),
                LocalDateTime.of(2026, 10, 20, 10, 30, 0));
    }
}
