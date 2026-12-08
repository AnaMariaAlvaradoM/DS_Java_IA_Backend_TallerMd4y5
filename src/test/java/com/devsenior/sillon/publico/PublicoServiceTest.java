package com.devsenior.sillon.publico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.devsenior.sillon.cita.Cita;
import com.devsenior.sillon.cita.CitaRepository;
import com.devsenior.sillon.cita.CitaRequest;
import com.devsenior.sillon.cita.CitaResponse;
import com.devsenior.sillon.cita.CitaService;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.OrigenCita;
import com.devsenior.sillon.cita.ReglasAgenda;
import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PublicoServiceTest {

    private static final LocalDate MARTES = LocalDate.of(2026, 10, 20);
    private static final LocalDateTime CREACION = MARTES.atTime(10, 30);

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private CitaService citaService;

    private PublicoService publicoService;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"),
                ZoneId.of("America/Bogota"));
        publicoService = new PublicoService(salonRepository, servicioRepository, usuarioRepository,
                citaRepository, new ReglasAgenda(), citaService, new PublicoMapper(), reloj);
    }

    @Test
    void catalogoDevuelveHorarioServiciosYEstilistasActivos() {
        Salon salon = salon();
        Servicio corte = servicio(10L, "Corte", 45, 35000, true);
        Servicio barba = servicio(20L, "Barba", 30, 20000, true);
        Servicio inactivo = servicio(30L, "Inactivo", 30, 10000, false);
        Usuario mateo = estilista(20L, "Mateo Gil", true);
        when(mateo.getServicios()).thenReturn(Set.of(barba, corte, inactivo));

        when(salonRepository.findBySlug("barberia")).thenReturn(Optional.of(salon));
        when(servicioRepository.findBySalonIdAndActivoTrueOrderByNombreAsc(1L))
                .thenReturn(List.of(barba, corte));
        when(usuarioRepository.findBySalonIdAndRolAndActivoTrueOrderByNombreAsc(1L, Rol.ESTILISTA))
                .thenReturn(List.of(mateo));

        CatalogoSalonResponse respuesta = publicoService.catalogo("barberia");

        assertEquals("Barbería", respuesta.nombre());
        assertEquals("barberia", respuesta.slug());
        assertEquals("Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.",
                respuesta.horario());
        assertEquals(2, respuesta.servicios().size());
        assertEquals(1, respuesta.estilistas().size());
        assertEquals(List.of(10L, 20L), respuesta.estilistas().get(0).servicioIds());
        assertFalse(respuesta.toString().contains("@"));
        verify(salonRepository).findBySlug("barberia");
    }

    @Test
    void catalogoDeSlugInexistenteDa404() {
        when(salonRepository.findBySlug("no-existe")).thenReturn(Optional.empty());

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> publicoService.catalogo("no-existe"));

        assertEquals(404, ex.getCodigo());
        verify(servicioRepository, never()).findBySalonIdAndActivoTrueOrderByNombreAsc(1L);
    }

    @Test
    void disponibilidadDescuentaLaCitaQueOcupaLaAgenda() {
        Salon salon = salon();
        Servicio corte = servicio(10L, "Corte", 45, 35000, true);
        Usuario mateo = estilista(20L, "Mateo Gil", true);
        Cita ocupada = cita(MARTES.atTime(10, 0), MARTES.atTime(10, 45), EstadoCita.CONFIRMADA);

        when(salonRepository.findBySlug("barberia")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(corte));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(mateo));
        when(mateo.ofreceServicio(10L)).thenReturn(true);
        when(citaRepository
                .findBySalonIdAndEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        eq(1L), eq(20L), anyCollection(), eq(MARTES.atStartOfDay()),
                        eq(MARTES.plusDays(1).atStartOfDay())))
                .thenReturn(List.of(ocupada));

        DisponibilidadResponse respuesta = publicoService.disponibilidad("barberia", 10L, 20L, MARTES);

        assertEquals(MARTES, respuesta.fecha());
        assertEquals(10L, respuesta.servicio().id());
        assertEquals(20L, respuesta.estilista().id());
        assertEquals(45, respuesta.duracionMinutos());
        assertTrue(respuesta.horariosLibres().contains("11:00:00"));
        assertFalse(respuesta.horariosLibres().contains("09:30:00"));
        assertFalse(respuesta.horariosLibres().contains("10:00:00"));
        assertFalse(respuesta.horariosLibres().contains("10:30:00"));
    }

    @Test
    void disponibilidadEnDomingoCerradoDevuelveListaVacia() {
        LocalDate domingo = LocalDate.of(2026, 10, 18);
        Salon salon = salon();
        Servicio corte = servicio(10L, "Corte", 45, 35000, true);
        Usuario mateo = estilista(20L, "Mateo Gil", true);

        when(salonRepository.findBySlug("barberia")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(corte));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(mateo));
        when(mateo.ofreceServicio(10L)).thenReturn(true);
        when(citaRepository
                .findBySalonIdAndEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        eq(1L), eq(20L), anyCollection(), eq(domingo.atStartOfDay()),
                        eq(domingo.plusDays(1).atStartOfDay())))
                .thenReturn(List.of());

        DisponibilidadResponse respuesta = publicoService.disponibilidad("barberia", 10L, 20L, domingo);

        assertTrue(respuesta.horariosLibres().isEmpty());
    }

    @Test
    void disponibilidadRechazaServicioInexistenteODeOtroSalon() {
        Salon salon = salon();
        when(salonRepository.findBySlug("barberia")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.empty());

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> publicoService.disponibilidad("barberia", 10L, 20L, MARTES));

        assertEquals(404, ex.getCodigo());
        verify(usuarioRepository, never()).findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA);
    }

    @Test
    void disponibilidadRechazaServicioInactivo() {
        Salon salon = salon();
        Servicio servicio = servicio(10L, "Corte", 45, 35000, false);
        when(salonRepository.findBySlug("barberia")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> publicoService.disponibilidad("barberia", 10L, 20L, MARTES));

        assertEquals(409, ex.getCodigo());
        verify(usuarioRepository, never()).findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA);
    }

    @Test
    void disponibilidadRechazaEstilistaQueNoOfreceElServicio() {
        Salon salon = salon();
        Servicio servicio = servicio(10L, "Corte", 45, 35000, true);
        Usuario estilista = estilista(20L, "Mateo Gil", true);
        when(salonRepository.findBySlug("barberia")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
        when(estilista.ofreceServicio(10L)).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> publicoService.disponibilidad("barberia", 10L, 20L, MARTES));

        assertEquals(409, ex.getCodigo());
        verify(citaRepository, never())
                .findBySalonIdAndEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        eq(1L), eq(20L), anyCollection(), eq(MARTES.atStartOfDay()),
                        eq(MARTES.plusDays(1).atStartOfDay()));
    }

    @Test
    void reservaDelegaEnElAgendamientoEnLinea() {
        Salon salon = salon();
        CitaRequest request = new CitaRequest("Valentina", "3001112233", 10L, 20L,
                MARTES.atTime(15, 0), null);
        CitaResponse esperada = new CitaResponse(null, MARTES.atTime(15, 0), MARTES.atTime(15, 45),
                EstadoCita.PENDIENTE, OrigenCita.EN_LINEA, 35000, 10L, "Corte", 20L, "Mateo Gil",
                "Valentina", "3001112233", null, CREACION, CREACION);
        when(salonRepository.findBySlug("barberia")).thenReturn(Optional.of(salon));
        when(citaService.agendarEnLinea(1L, request)).thenReturn(esperada);

        CitaResponse respuesta = publicoService.reservar("barberia", request);

        assertSame(esperada, respuesta);
        verify(citaService).agendarEnLinea(1L, request);
    }

    @Test
    void reservaConSlugInexistenteDa404() {
        when(salonRepository.findBySlug("no-existe")).thenReturn(Optional.empty());
        CitaRequest request = new CitaRequest("Valentina", "3001112233", 10L, 20L,
                MARTES.atTime(15, 0), null);

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> publicoService.reservar("no-existe", request));

        assertEquals(404, ex.getCodigo());
        verify(citaService, never()).agendarEnLinea(1L, request);
    }

    private Salon salon() {
        Salon salon = mock(Salon.class);
        when(salon.getId()).thenReturn(1L);
        when(salon.getNombre()).thenReturn("Barbería");
        when(salon.getSlug()).thenReturn("barberia");
        when(salon.getCiudad()).thenReturn("Bogotá");
        when(salon.getDireccion()).thenReturn("Calle 1");
        when(salon.getTelefono()).thenReturn("3001234567");
        when(salon.getConfiguracion()).thenReturn(ConfiguracionSalon.porDefecto());
        return salon;
    }

    private Servicio servicio(Long id, String nombre, int duracion, int precio, boolean activo) {
        Servicio servicio = mock(Servicio.class);
        when(servicio.getId()).thenReturn(id);
        when(servicio.getNombre()).thenReturn(nombre);
        when(servicio.getDescripcion()).thenReturn("Descripción de " + nombre);
        when(servicio.getDuracionMinutos()).thenReturn(duracion);
        when(servicio.getPrecio()).thenReturn(precio);
        when(servicio.isActivo()).thenReturn(activo);
        return servicio;
    }

    private Usuario estilista(Long id, String nombre, boolean activo) {
        Usuario estilista = mock(Usuario.class);
        when(estilista.getId()).thenReturn(id);
        when(estilista.getNombre()).thenReturn(nombre);
        when(estilista.isActivo()).thenReturn(activo);
        return estilista;
    }

    private Cita cita(LocalDateTime inicio, LocalDateTime fin, EstadoCita estado) {
        return new Cita(null, null, null, null, inicio, fin, 35000, estado, OrigenCita.SALON,
                null, CREACION, CREACION);
    }
}
