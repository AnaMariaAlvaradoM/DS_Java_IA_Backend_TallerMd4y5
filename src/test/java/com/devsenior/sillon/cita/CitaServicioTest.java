package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteServicio;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

class CitaServicioTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 23, 10, 0);
    private static final LocalDateTime FUTURO = LocalDateTime.of(2026, 11, 25, 9, 0);

    private CitaRepository citaRepository;
    private ServicioRepository servicioRepository;
    private UsuarioRepository usuarioRepository;
    private SalonRepository salonRepository;
    private ClienteServicio clienteServicio;
    private CitaServicio servicio;

    private Salon salon;
    private Servicio servicioCorte;
    private Usuario estilista;
    private Usuario dueno;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        citaRepository = mock(CitaRepository.class);
        servicioRepository = mock(ServicioRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        salonRepository = mock(SalonRepository.class);
        clienteServicio = mock(ClienteServicio.class);
        Clock reloj = Clock.fixed(Instant.parse("2026-11-23T15:00:00Z"),
                ZoneId.of("America/Bogota"));
        servicio = new CitaServicio(citaRepository, servicioRepository, usuarioRepository,
                salonRepository, clienteServicio, new ReglasAgenda(), reloj);

        salon = new Salon();
        salon.setId(1L);
        salon.setNombre("Barberia Central");
        salon.setSlug("barberia-central");
        salon.setCiudad("Bogota");
        salon.setDireccion("Calle 1 # 2-3");
        salon.setPlan(Plan.GRATIS);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());

        servicioCorte = new Servicio();
        servicioCorte.setId(10L);
        servicioCorte.setNombre("Corte");
        servicioCorte.setDuracionMinutos(30);
        servicioCorte.setPrecio(20000L);
        servicioCorte.setActivo(true);

        estilista = new Usuario();
        estilista.setId(2L);
        estilista.setNombre("Mateo");
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setSalon(salon);
        estilista.setServicios(Set.of(servicioCorte));

        dueno = new Usuario();
        dueno.setId(1L);
        dueno.setEmail("dueno@barberia.com");
        dueno.setPassword("clave");
        dueno.setRol(Rol.DUENO);
        dueno.setActivo(true);
        dueno.setSalon(salon);

        cliente = new Cliente();
        cliente.setId(50L);
        cliente.setNombre("Ana");
        cliente.setTelefono("3001112233");
    }

    @Test
    void crearDelSalonGeneraCitaConfirmada() {
        prepararAgendamientoExitoso();
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocacion -> {
            Cita guardada = invocacion.getArgument(0);
            guardada.setId(99L);
            return guardada;
        });

        CitaRespuesta respuesta = servicio.crearDelSalon(1L, solicitud(FUTURO));

        assertEquals(99L, respuesta.id());
        assertEquals(EstadoCita.CONFIRMADA, respuesta.estado());
        assertEquals(OrigenCita.SALON, respuesta.origen());
        assertEquals("Corte", respuesta.servicioNombre());
        assertEquals(20000L, respuesta.precio());
        assertEquals(AHORA, respuesta.fechaCreacion());
    }

    @Test
    void reservarEnLineaGeneraCitaPendiente() {
        prepararAgendamientoExitoso();
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocacion -> {
            Cita guardada = invocacion.getArgument(0);
            guardada.setId(98L);
            return guardada;
        });

        CitaRespuesta respuesta = servicio.reservarEnLinea(1L, solicitud(FUTURO));

        assertEquals(EstadoCita.PENDIENTE, respuesta.estado());
        assertEquals(OrigenCita.EN_LINEA, respuesta.origen());
    }

    @Test
    void servicioInexistenteGenera404() {
        prepararBaseAgendamiento();
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> servicio.crearDelSalon(1L, solicitud(FUTURO)));
    }

    @Test
    void servicioInactivoSeRechaza() {
        prepararBaseAgendamiento();
        servicioCorte.setActivo(false);
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicioCorte));

        assertThrows(ReglaNegocioException.class,
                () -> servicio.crearDelSalon(1L, solicitud(FUTURO)));
    }

    @Test
    void estilistaDeOtroSalonGenera404() {
        prepararBaseAgendamiento();
        Salon otroSalon = new Salon();
        otroSalon.setId(9L);
        estilista.setSalon(otroSalon);
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicioCorte));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(estilista));

        assertThrows(NoEncontradoException.class,
                () -> servicio.crearDelSalon(1L, solicitud(FUTURO)));
    }

    @Test
    void citaEnElPasadoSeRechaza() {
        prepararBaseAgendamiento();
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicioCorte));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(estilista));

        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> servicio.crearDelSalon(1L, solicitud(AHORA.minusHours(1))));
        assertTrue(excepcion.getMessage().contains("pasado"));
    }

    @Test
    void domingoCerradoSeRechaza() {
        prepararBaseAgendamiento();
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicioCorte));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(estilista));

        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> servicio.crearDelSalon(1L, solicitud(LocalDateTime.of(2026, 11, 29, 10, 0))));
        assertTrue(excepcion.getMessage().contains("domingos"));
    }

    @Test
    void cruceDeCitaSeRechaza() {
        prepararBaseAgendamiento();
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicioCorte));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(estilista));
        when(citaRepository.hayCruce(eq(1L), eq(2L), anyList(), any(), any())).thenReturn(true);

        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> servicio.crearDelSalon(1L, solicitud(FUTURO)));
        assertTrue(excepcion.getMessage().contains("cruza"));
    }

    @Test
    void cambiarEstadoPermiteConfirmarUnaCitaPendiente() {
        Cita cita = cita(99L, EstadoCita.PENDIENTE, estilista);
        when(citaRepository.findByIdAndSalonId(99L, 1L)).thenReturn(Optional.of(cita));
        when(citaRepository.saveAndFlush(any(Cita.class))).thenAnswer(invocacion ->
                invocacion.getArgument(0));

        CitaRespuesta respuesta = servicio.cambiarEstado(1L, new UsuarioPrincipal(dueno), 99L,
                EstadoCita.CONFIRMADA);

        assertEquals(EstadoCita.CONFIRMADA, respuesta.estado());
        assertEquals(AHORA, respuesta.fechaActualizacion());
    }

    @Test
    void cambiarEstadoInvalidoSeRechaza() {
        Cita cita = cita(99L, EstadoCita.CONFIRMADA, estilista);
        when(citaRepository.findByIdAndSalonId(99L, 1L)).thenReturn(Optional.of(cita));

        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> servicio.cambiarEstado(1L, new UsuarioPrincipal(dueno), 99L,
                        EstadoCita.PENDIENTE));
        assertTrue(excepcion.getMessage().contains("CONFIRMADA"));
        verify(citaRepository, never()).saveAndFlush(any(Cita.class));
    }

    @Test
    void estilistaNoPuedeCambiarCitaDeOtroEstilista() {
        Usuario otroEstilista = new Usuario();
        otroEstilista.setId(3L);
        otroEstilista.setNombre("Sara");
        otroEstilista.setRol(Rol.ESTILISTA);
        otroEstilista.setActivo(true);
        otroEstilista.setSalon(salon);
        Cita cita = cita(99L, EstadoCita.CONFIRMADA, estilista);
        when(citaRepository.findByIdAndSalonId(99L, 1L)).thenReturn(Optional.of(cita));

        assertThrows(NoEncontradoException.class,
                () -> servicio.cambiarEstado(1L, new UsuarioPrincipal(otroEstilista), 99L,
                        EstadoCita.COMPLETADA));
    }

    @Test
    void estilistaSoloPuedeMarcarCompletadaONoAsistio() {
        Cita cita = cita(99L, EstadoCita.CONFIRMADA, estilista);
        when(citaRepository.findByIdAndSalonId(99L, 1L)).thenReturn(Optional.of(cita));

        assertThrows(AccionNoPermitidaException.class,
                () -> servicio.cambiarEstado(1L, new UsuarioPrincipal(estilista), 99L,
                        EstadoCita.CANCELADA));
    }

    @Test
    void listarFiltraLasCitasDelEstilista() {
        Cita propia = cita(1L, EstadoCita.CONFIRMADA, estilista);
        Usuario estilistaAjeno = new Usuario();
        estilistaAjeno.setId(3L);
        Cita ajena = cita(2L, EstadoCita.CONFIRMADA, estilistaAjeno);
        when(citaRepository
                .findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        eq(1L), any(), any()))
                .thenReturn(List.of(propia, ajena));

        List<CitaRespuesta> citas = servicio.listar(1L, FUTURO.toLocalDate(),
                new UsuarioPrincipal(estilista));

        assertEquals(1, citas.size());
        assertEquals(1L, citas.get(0).id());
    }

    @Test
    void listarDelDuenoVeTodasLasCitas() {
        Cita propia = cita(1L, EstadoCita.CONFIRMADA, estilista);
        Cita ajena = cita(2L, EstadoCita.CONFIRMADA, estilista);
        when(citaRepository
                .findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        eq(1L), any(), any()))
                .thenReturn(List.of(propia, ajena));

        List<CitaRespuesta> citas = servicio.listar(1L, FUTURO.toLocalDate(),
                new UsuarioPrincipal(dueno));

        assertEquals(2, citas.size());
    }

    private void prepararBaseAgendamiento() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
    }

    private void prepararAgendamientoExitoso() {
        prepararBaseAgendamiento();
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicioCorte));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(estilista));
        when(citaRepository.hayCruce(eq(1L), eq(2L), anyList(), any(), any())).thenReturn(false);
        when(clienteServicio.buscarOCrear(1L, "Ana", "3001112233")).thenReturn(cliente);
    }

    private static CitaSolicitud solicitud(LocalDateTime inicio) {
        return new CitaSolicitud("Ana", "3001112233", 10L, 2L, inicio, null);
    }

    private Cita cita(Long id, EstadoCita estado, Usuario estilistaDeLaCita) {
        Cita cita = new Cita();
        cita.setId(id);
        cita.setSalon(salon);
        cita.setServicio(servicioCorte);
        cita.setEstilista(estilistaDeLaCita);
        cita.setCliente(cliente);
        cita.setInicio(FUTURO);
        cita.setFin(FUTURO.plusMinutes(30));
        cita.setEstado(estado);
        cita.setOrigen(OrigenCita.SALON);
        cita.setPrecio(20000L);
        cita.setFechaCreacion(AHORA);
        cita.setFechaActualizacion(AHORA);
        return cita;
    }
}
