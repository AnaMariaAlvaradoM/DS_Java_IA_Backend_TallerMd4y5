package com.devsenior.sillon.salon.service;

import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.dto.RespuestaSalon;
import com.devsenior.sillon.salon.dto.SolicitudConfiguracionSalon;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.LocalTime;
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
class ServicioSalonTest {

    @Mock
    private SalonRepository salonRepository;

    @InjectMocks
    private ServicioSalon servicioSalon;

    @Test
    void obtenerMiSalonDebeDevolverPlanGratisYDiezCreditos() {
        Salon salon = crearSalonEjemplo(10L);
        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));

        RespuestaSalon respuesta = servicioSalon.obtenerMiSalon(10L);

        assertEquals(10L, respuesta.id());
        assertEquals("Barbería La Navaja", respuesta.nombre());
        assertEquals(Plan.GRATIS, respuesta.plan());
        assertEquals(10, respuesta.creditosIa());
        assertEquals(LocalTime.of(8, 0), respuesta.configuracion().horaApertura());
        assertEquals(LocalTime.of(19, 0), respuesta.configuracion().horaCierre());
        assertFalse(respuesta.configuracion().abreDomingos());
        assertEquals(30, respuesta.configuracion().intervaloMinutos());
    }

    @Test
    void obtenerMiSalonInexistenteDebeLanzar404() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicioSalon.obtenerMiSalon(99L));
    }

    @Test
    void actualizarConfiguracionValidaDebeGuardarYRetornarActualizada() {
        Salon salon = crearSalonEjemplo(10L);
        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));
        when(salonRepository.save(any(Salon.class))).thenAnswer(inv -> inv.getArgument(0));

        SolicitudConfiguracionSalon solicitud = new SolicitudConfiguracionSalon(
                LocalTime.of(9, 0),
                LocalTime.of(20, 0),
                true,
                45
        );

        RespuestaSalon respuesta = servicioSalon.actualizarConfiguracion(10L, solicitud);

        assertEquals(LocalTime.of(9, 0), respuesta.configuracion().horaApertura());
        assertEquals(LocalTime.of(20, 0), respuesta.configuracion().horaCierre());
        assertTrue(respuesta.configuracion().abreDomingos());
        assertEquals(45, respuesta.configuracion().intervaloMinutos());
        verify(salonRepository).save(salon);
    }

    @Test
    void actualizarConfiguracionConAperturaPosteriorACierreDebeLanzar409() {
        SolicitudConfiguracionSalon solicitud = new SolicitudConfiguracionSalon(
                LocalTime.of(19, 0),
                LocalTime.of(8, 0),
                false,
                30
        );

        assertThrows(ReglaDeNegocioException.class, () -> servicioSalon.actualizarConfiguracion(10L, solicitud));
        verify(salonRepository, never()).save(any());
    }

    @Test
    void actualizarConfiguracionConAperturaIgualACierreDebeLanzar409() {
        SolicitudConfiguracionSalon solicitud = new SolicitudConfiguracionSalon(
                LocalTime.of(10, 0),
                LocalTime.of(10, 0),
                false,
                30
        );

        assertThrows(ReglaDeNegocioException.class, () -> servicioSalon.actualizarConfiguracion(10L, solicitud));
        verify(salonRepository, never()).save(any());
    }

    private Salon crearSalonEjemplo(Long id) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("Barbería La Navaja");
        salon.setSlug("barberia-la-navaja");
        salon.setCiudad("Bogotá");
        salon.setDireccion("Calle 100 # 15-20");
        salon.setTelefono("3001234567");
        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(10);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        salon.setFechaCreacion(LocalDateTime.of(2026, 12, 2, 10, 0, 0));
        return salon;
    }
}
