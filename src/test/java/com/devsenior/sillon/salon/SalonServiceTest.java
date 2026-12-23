package com.devsenior.sillon.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.dto.ConfiguracionSalonRequest;
import com.devsenior.sillon.salon.dto.SalonResponse;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
    void obtieneMiSalonPorId() {
        Salon salon = crearSalonEjemplo(1L);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        SalonResponse respuesta = salonService.obtenerMiSalon(1L);

        assertEquals(1L, respuesta.id());
        assertEquals("Barbería La Navaja", respuesta.nombre());
        assertEquals("barberia-la-navaja", respuesta.slug());
        assertEquals(Plan.GRATIS, respuesta.plan());
        assertEquals(10, respuesta.creditosIa());
        assertNotNull(respuesta.configuracion());
        assertEquals(30, respuesta.configuracion().intervaloMinutos());
    }

    @Test
    void lanza404SiElSalonNoExiste() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> salonService.obtenerMiSalon(99L));
    }

    @Test
    void actualizaConfiguracionCuandoHorarioEsValido() {
        Salon salon = crearSalonEjemplo(1L);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(salonRepository.save(any(Salon.class))).thenAnswer(inv -> inv.getArgument(0));

        ConfiguracionSalonRequest request = new ConfiguracionSalonRequest(
                LocalTime.of(9, 0),
                LocalTime.of(20, 0),
                true,
                45
        );

        SalonResponse respuesta = salonService.actualizarConfiguracion(1L, request);

        assertEquals(LocalTime.of(9, 0), respuesta.configuracion().horaApertura());
        assertEquals(LocalTime.of(20, 0), respuesta.configuracion().horaCierre());
        assertTrue(respuesta.configuracion().abreDomingos());
        assertEquals(45, respuesta.configuracion().intervaloMinutos());
        verify(salonRepository).save(salon);
    }

    @Test
    void rechazaConfiguracionCuandoAperturaNoEsAnteriorAlCierre() {
        ConfiguracionSalonRequest aperturaPosterior = new ConfiguracionSalonRequest(
                LocalTime.of(20, 0),
                LocalTime.of(8, 0),
                false,
                30
        );
        ConfiguracionSalonRequest aperturaIgual = new ConfiguracionSalonRequest(
                LocalTime.of(9, 0),
                LocalTime.of(9, 0),
                false,
                30
        );

        assertThrows(ConflictoException.class, () -> salonService.actualizarConfiguracion(1L, aperturaPosterior));
        assertThrows(ConflictoException.class, () -> salonService.actualizarConfiguracion(1L, aperturaIgual));
        verify(salonRepository, never()).save(any());
    }

    private Salon crearSalonEjemplo(Long id) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("Barbería La Navaja");
        salon.setSlug("barberia-la-navaja");
        salon.setCiudad("Medellín");
        salon.setDireccion("Calle 10 # 43-20");
        salon.setTelefono("604 555 1234");
        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(10);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        salon.setFechaCreacion(LocalDateTime.of(2026, 12, 1, 10, 0, 0));
        return salon;
    }
}
