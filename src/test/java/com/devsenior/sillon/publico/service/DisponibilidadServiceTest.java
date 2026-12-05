package com.devsenior.sillon.publico.service;

import com.devsenior.sillon.cita.model.Cita;
import com.devsenior.sillon.cita.model.EstadoCita;
import com.devsenior.sillon.cita.repository.CitaRepository;
import com.devsenior.sillon.cita.service.ReglasAgenda;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.publico.dto.RespuestaDisponibilidad;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.servicio.repository.ServicioRepository;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DisponibilidadServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Bogota");
    // 2026-12-10 08:00 America/Bogota
    private static final Clock RELOJ_FIJO = Clock.fixed(
            LocalDateTime.of(2026, 12, 10, 8, 0).atZone(ZONA).toInstant(),
            ZONA
    );

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private CitaRepository citaRepository;

    private DisponibilidadService disponibilidadService;
    private Salon salon;
    private Servicio servicio;
    private Usuario estilista;

    @BeforeEach
    void configurar() {
        disponibilidadService = new DisponibilidadService(
                salonRepository,
                servicioRepository,
                usuarioRepository,
                citaRepository,
                new ReglasAgenda(),
                RELOJ_FIJO
        );

        salon = new Salon();
        salon.setId(1L);
        salon.setNombre("La Navaja");
        salon.setSlug("la-navaja");
        salon.setConfiguracion(ConfiguracionSalon.porDefecto()); // 08:00 a 19:00, intervalo 30

        servicio = new Servicio();
        servicio.setId(10L);
        servicio.setSalon(salon);
        servicio.setNombre("Corte clásico");
        servicio.setDuracionMinutos(45);
        servicio.setPrecio(35000);
        servicio.setActivo(true);

        estilista = new Usuario();
        estilista.setId(20L);
        estilista.setSalon(salon);
        estilista.setNombre("Ana López");
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setServicios(Set.of(servicio));
    }

    @Test
    void consultarDebeExcluirHorariosQueSeCruzanConCitaDe45MinutosALas10() {
        LocalDate fecha = LocalDate.of(2026, 12, 10);
        Cita citaExistente = new Cita();
        citaExistente.setInicio(LocalDateTime.of(2026, 12, 10, 10, 0));
        citaExistente.setFin(LocalDateTime.of(2026, 12, 10, 10, 45));
        citaExistente.setEstado(EstadoCita.PENDIENTE);

        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));
        when(citaRepository.findBySalonIdAndEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                1L,
                20L,
                List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA),
                fecha.atStartOfDay(),
                fecha.plusDays(1).atStartOfDay()
        )).thenReturn(List.of(citaExistente));

        RespuestaDisponibilidad respuesta = disponibilidadService.consultar("la-navaja", 10L, 20L, fecha);

        assertEquals(fecha, respuesta.fecha());
        assertEquals("Corte clásico", respuesta.servicio());
        assertEquals("Ana López", respuesta.estilista());
        assertEquals(45, respuesta.duracionMinutos());
        assertFalse(respuesta.horariosLibres().contains(LocalTime.of(9, 30)));
        assertFalse(respuesta.horariosLibres().contains(LocalTime.of(10, 0)));
        assertFalse(respuesta.horariosLibres().contains(LocalTime.of(10, 30)));
        assertTrue(respuesta.horariosLibres().contains(LocalTime.of(11, 0)));
    }

    @Test
    void consultarConSlugInexistenteDebeLanzar404() {
        when(salonRepository.findBySlug("inexistente")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> disponibilidadService.consultar("inexistente", 10L, 20L, LocalDate.of(2026, 12, 10)));
    }

    @Test
    void consultarConServicioInactivoDebeLanzar409() {
        servicio.setActivo(false);
        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));

        assertThrows(ReglaDeNegocioException.class,
                () -> disponibilidadService.consultar("la-navaja", 10L, 20L, LocalDate.of(2026, 12, 10)));
    }

    @Test
    void consultarConEstilistaQueNoOfreceElServicioDebeLanzar409() {
        estilista.setServicios(Set.of());
        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));

        assertThrows(ReglaDeNegocioException.class,
                () -> disponibilidadService.consultar("la-navaja", 10L, 20L, LocalDate.of(2026, 12, 10)));
    }
}
