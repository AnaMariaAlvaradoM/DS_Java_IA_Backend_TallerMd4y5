package com.devsenior.sillon.publico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.cita.Cita;
import com.devsenior.sillon.cita.CitaRepository;
import com.devsenior.sillon.cita.ReglasAgenda;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.publico.dto.DisponibilidadResponse;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DisponibilidadServiceTest {

    // 2026-12-01 08:00:00 America/Bogota
    private static final Clock RELOJ_FIJO = Clock.fixed(
            Instant.parse("2026-12-01T13:00:00Z"),
            ZoneId.of("America/Bogota")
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

    @BeforeEach
    void setUp() {
        disponibilidadService = new DisponibilidadService(
                salonRepository,
                servicioRepository,
                usuarioRepository,
                citaRepository,
                new ReglasAgenda(),
                RELOJ_FIJO
        );
    }

    @Test
    void calculaHorariosLibresDescontandoCitasOcupadas() {
        Salon salon = crearSalon(1L, "barberia-la-navaja",
                new ConfiguracionSalon(LocalTime.of(9, 0), LocalTime.of(12, 0), false, 30));
        Servicio servicio = crearServicio(10L, "Corte y barba", 45, true, salon);
        Usuario estilista = crearEstilista(20L, "Carlos", true, salon, Set.of(servicio));

        LocalDate fecha = LocalDate.of(2026, 12, 2);
        Cita citaOcupada = new Cita();
        citaOcupada.setInicio(LocalDateTime.of(2026, 12, 2, 10, 0));
        citaOcupada.setFin(LocalDateTime.of(2026, 12, 2, 10, 45));

        when(salonRepository.findBySlug("barberia-la-navaja")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));
        when(citaRepository.findBySalonIdAndEstilistaIdAndEstadoInAndInicioBetweenOrderByInicioAsc(
                eq(1L),
                eq(20L),
                anyCollection(),
                eq(fecha.atStartOfDay()),
                eq(fecha.atTime(LocalTime.MAX))
        )).thenReturn(List.of(citaOcupada));

        DisponibilidadResponse respuesta = disponibilidadService.consultarDisponibilidad(
                "barberia-la-navaja",
                10L,
                20L,
                fecha
        );

        // Con reserva 10:00-10:45 y duración 45 min:
        // 09:00-09:45 libre; 09:30-10:15, 10:00-10:45 y 10:30-11:15 se cruzan; 11:00-11:45 libre.
        assertEquals(fecha, respuesta.fecha());
        assertEquals("Corte y barba", respuesta.servicio());
        assertEquals("Carlos", respuesta.estilista());
        assertEquals(45, respuesta.duracionMinutos());
        assertEquals(List.of(LocalTime.of(9, 0), LocalTime.of(11, 0)), respuesta.horariosLibres());
    }

    @Test
    void lanza404SiSalonServicioOEstilistaNoExiste() {
        LocalDate fecha = LocalDate.of(2026, 12, 2);
        Salon salon = crearSalon(1L, "barberia-la-navaja", ConfiguracionSalon.porDefecto());
        Servicio servicio = crearServicio(10L, "Corte", 30, true, salon);

        when(salonRepository.findBySlug("inexistente")).thenReturn(Optional.empty());
        assertThrows(
                RecursoNoEncontradoException.class,
                () -> disponibilidadService.consultarDisponibilidad("inexistente", 10L, 20L, fecha)
        );

        when(salonRepository.findBySlug("barberia-la-navaja")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(99L, 1L)).thenReturn(Optional.empty());
        assertThrows(
                RecursoNoEncontradoException.class,
                () -> disponibilidadService.consultarDisponibilidad("barberia-la-navaja", 99L, 20L, fecha)
        );

        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(99L, 1L, Rol.ESTILISTA)).thenReturn(Optional.empty());
        assertThrows(
                RecursoNoEncontradoException.class,
                () -> disponibilidadService.consultarDisponibilidad("barberia-la-navaja", 10L, 99L, fecha)
        );
    }

    @Test
    void lanza409SiServicioInactivoEstilistaInactivoONoOfreceServicio() {
        LocalDate fecha = LocalDate.of(2026, 12, 2);
        Salon salon = crearSalon(1L, "barberia-la-navaja", ConfiguracionSalon.porDefecto());
        Servicio servicioInactivo = crearServicio(10L, "Corte", 30, false, salon);
        Servicio servicioActivo = crearServicio(11L, "Barba", 20, true, salon);
        Servicio otroServicio = crearServicio(12L, "Tinte", 60, true, salon);
        Usuario estilistaInactivo = crearEstilista(20L, "Ana", false, salon, Set.of(servicioActivo));
        Usuario estilistaSinServicio = crearEstilista(21L, "Luis", true, salon, Set.of(otroServicio));

        when(salonRepository.findBySlug("barberia-la-navaja")).thenReturn(Optional.of(salon));

        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicioInactivo));
        assertThrows(
                ConflictoException.class,
                () -> disponibilidadService.consultarDisponibilidad("barberia-la-navaja", 10L, 20L, fecha)
        );

        when(servicioRepository.findByIdAndSalonId(11L, 1L)).thenReturn(Optional.of(servicioActivo));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilistaInactivo));
        assertThrows(
                ConflictoException.class,
                () -> disponibilidadService.consultarDisponibilidad("barberia-la-navaja", 11L, 20L, fecha)
        );

        when(usuarioRepository.findByIdAndSalonIdAndRol(21L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilistaSinServicio));
        assertThrows(
                ConflictoException.class,
                () -> disponibilidadService.consultarDisponibilidad("barberia-la-navaja", 11L, 21L, fecha)
        );
    }

    private Salon crearSalon(Long id, String slug, ConfiguracionSalon config) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setSlug(slug);
        salon.setConfiguracion(config);
        return salon;
    }

    private Servicio crearServicio(Long id, String nombre, int duracion, boolean activo, Salon salon) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setNombre(nombre);
        servicio.setDuracionMinutos(duracion);
        servicio.setActivo(activo);
        servicio.setSalon(salon);
        return servicio;
    }

    private Usuario crearEstilista(Long id, String nombre, boolean activo, Salon salon, Set<Servicio> servicios) {
        Usuario estilista = new Usuario();
        estilista.setId(id);
        estilista.setNombre(nombre);
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(activo);
        estilista.setSalon(salon);
        estilista.setServicios(servicios);
        return estilista;
    }
}
