package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteService;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CitaServiceTest {

    private static final LocalDate MARTES = LocalDate.of(2026, 10, 20);
    private static final LocalDateTime CREACION = MARTES.atTime(10, 30);

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ClienteService clienteService;

    private CitaService citaService;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-10-20T15:30:00Z"), ZoneId.of("America/Bogota"));
        citaService = new CitaService(citaRepository, salonRepository, servicioRepository,
                usuarioRepository, clienteService, new ReglasAgenda(), new CitaMapper(), reloj);
    }

    @Test
    void agendaCitaCopiandoPrecioYNormalizandoNota() {
        Salon salon = salon();
        Servicio servicio = servicio(10L, "Corte clásico", 45, 35000, true);
        Usuario estilista = estilista(20L, "Mateo", true);
        Cliente cliente = cliente("Sara", "3001112233");
        LocalDateTime inicio = MARTES.atTime(11, 0);
        LocalDateTime fin = MARTES.atTime(11, 45);

        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
        when(estilista.ofreceServicio(10L)).thenReturn(true);
        when(clienteService.buscarOCrear(1L, "Sara", "3001112233")).thenReturn(cliente);
        when(citaRepository.saveAndFlush(any(Cita.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        CitaResponse respuesta = citaService.agendarSalon(1L,
                new CitaRequest("Sara", "3001112233", 10L, 20L, inicio, "  Sin secador  "));

        ArgumentCaptor<Cita> captor = ArgumentCaptor.forClass(Cita.class);
        verify(citaRepository).saveAndFlush(captor.capture());
        Cita guardada = captor.getValue();
        assertSame(salon, guardada.getSalon());
        assertSame(servicio, guardada.getServicio());
        assertSame(estilista, guardada.getEstilista());
        assertSame(cliente, guardada.getCliente());
        assertEquals(inicio, guardada.getInicio());
        assertEquals(fin, guardada.getFin());
        assertEquals(35000, guardada.getPrecio());
        assertEquals(EstadoCita.CONFIRMADA, guardada.getEstado());
        assertEquals(OrigenCita.SALON, guardada.getOrigen());
        assertEquals("Sin secador", guardada.getNota());
        assertEquals(CREACION, guardada.getFechaCreacion());
        assertEquals(CREACION, guardada.getFechaActualizacion());

        assertNull(respuesta.id());
        assertEquals(10L, respuesta.servicioId());
        assertEquals("Corte clásico", respuesta.servicioNombre());
        assertEquals(20L, respuesta.estilistaId());
        assertEquals("Mateo", respuesta.estilistaNombre());
        assertEquals("Sara", respuesta.clienteNombre());
        assertEquals("3001112233", respuesta.clienteTelefono());
        assertEquals(35000, respuesta.precio());
        assertEquals(EstadoCita.CONFIRMADA, respuesta.estado());
        assertEquals(OrigenCita.SALON, respuesta.origen());
        assertEquals("Sin secador", respuesta.nota());
    }

    @Test
    void agendarEnLineaNacePendienteYEnLinea() {
        Salon salon = salon();
        Servicio servicio = servicio(10L, "Corte clásico", 45, 35000, true);
        Usuario estilista = estilista(20L, "Mateo", true);
        Cliente cliente = cliente("Valentina", "3001112233");
        LocalDateTime inicio = MARTES.atTime(11, 0);

        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
        when(estilista.ofreceServicio(10L)).thenReturn(true);
        when(clienteService.buscarOCrear(1L, "Valentina", "3001112233")).thenReturn(cliente);
        when(citaRepository.saveAndFlush(any(Cita.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        CitaResponse respuesta = citaService.agendarEnLinea(1L,
                new CitaRequest("Valentina", "3001112233", 10L, 20L, inicio, null));

        ArgumentCaptor<Cita> captor = ArgumentCaptor.forClass(Cita.class);
        verify(citaRepository).saveAndFlush(captor.capture());
        Cita guardada = captor.getValue();
        assertEquals(EstadoCita.PENDIENTE, guardada.getEstado());
        assertEquals(OrigenCita.EN_LINEA, guardada.getOrigen());
        assertEquals(35000, guardada.getPrecio());
        assertEquals(EstadoCita.PENDIENTE, respuesta.estado());
        assertEquals(OrigenCita.EN_LINEA, respuesta.origen());
    }

    @Test
    void rechazaServicioInactivoSinBuscarEstilista() {
        Servicio servicio = mock(Servicio.class);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon()));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(servicio.isActivo()).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> citaService.agendarSalon(1L, request(10L, 20L, MARTES.atTime(11, 0))));

        assertEquals(409, ex.getCodigo());
        verify(usuarioRepository, never()).findByIdAndSalonIdAndRol(any(), any(), any());
        verify(citaRepository, never()).saveAndFlush(any(Cita.class));
    }

    @Test
    void rechazaEstilistaInactivoSinCrearCliente() {
        Servicio servicio = servicio(10L, "Corte clásico", 45, 35000, true);
        Usuario estilista = mock(Usuario.class);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon()));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
        when(estilista.isActivo()).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> citaService.agendarSalon(1L, request(10L, 20L, MARTES.atTime(11, 0))));

        assertEquals(409, ex.getCodigo());
        verify(clienteService, never()).buscarOCrear(any(), any(), any());
        verify(citaRepository, never()).saveAndFlush(any(Cita.class));
    }

    @Test
    void rechazaEstilistaQueNoOfreceElServicio() {
        Servicio servicio = servicio(10L, "Corte clásico", 45, 35000, true);
        Usuario estilista = estilista(20L, "Mateo", true);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon()));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
        when(estilista.ofreceServicio(10L)).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> citaService.agendarSalon(1L, request(10L, 20L, MARTES.atTime(11, 0))));

        assertEquals(409, ex.getCodigo());
        verify(citaRepository, never())
                .existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        any(), any(), anyCollection(), any(), any());
        verify(clienteService, never()).buscarOCrear(any(), any(), any());
    }

    @Test
    void rechazaCitaEnElPasado() {
        Servicio servicio = servicio(10L, "Corte clásico", 45, 35000, true);
        Usuario estilista = estilista(20L, "Mateo", true);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon()));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
        when(estilista.ofreceServicio(10L)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> citaService.agendarSalon(1L, request(10L, 20L, MARTES.atTime(10, 0))));

        assertEquals(409, ex.getCodigo());
        verify(citaRepository, never())
                .existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        any(), any(), anyCollection(), any(), any());
    }

    @Test
    void rechazaCitaQueTerminaDespuesDelCierre() {
        Servicio servicio = servicio(10L, "Corte clásico", 45, 35000, true);
        Usuario estilista = estilista(20L, "Mateo", true);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon()));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
        when(estilista.ofreceServicio(10L)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> citaService.agendarSalon(1L, request(10L, 20L, MARTES.atTime(18, 45))));

        assertEquals(409, ex.getCodigo());
        verify(citaRepository, never())
                .existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        any(), any(), anyCollection(), any(), any());
    }

    @Test
    void rechazaCruceConOtraCita() {
        Servicio servicio = servicio(10L, "Corte clásico", 45, 35000, true);
        Usuario estilista = estilista(20L, "Mateo", true);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon()));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
        when(estilista.ofreceServicio(10L)).thenReturn(true);
        when(citaRepository
                .existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        any(), any(), anyCollection(), any(), any())).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> citaService.agendarSalon(1L, request(10L, 20L, MARTES.atTime(11, 0))));

        assertEquals(409, ex.getCodigo());
        verify(clienteService, never()).buscarOCrear(any(), any(), any());
        verify(citaRepository, never()).saveAndFlush(any(Cita.class));
    }

    @Test
    void listaCitasDelDuenoParaHoy() {
        Cita cita = citaCompleta(EstadoCita.CONFIRMADA, 20L, "Mateo");
        when(citaRepository.findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                eq(1L), eq(MARTES.atStartOfDay()), eq(MARTES.plusDays(1).atStartOfDay())))
                .thenReturn(List.of(cita));

        List<CitaResponse> respuesta = citaService.listar(1L, 99L, Rol.DUENO, null);

        assertEquals(1, respuesta.size());
        assertEquals("Mateo", respuesta.get(0).estilistaNombre());
        verify(citaRepository).findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                eq(1L), any(), any());
        verify(citaRepository, never())
                .findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        any(), any(), any(), any());
    }

    @Test
    void listaSoloLasCitasDelEstilistaAutenticado() {
        Cita cita = citaCompleta(EstadoCita.CONFIRMADA, 20L, "Mateo");
        when(citaRepository.findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                eq(1L), eq(20L), eq(MARTES.atStartOfDay()), eq(MARTES.plusDays(1).atStartOfDay())))
                .thenReturn(List.of(cita));

        List<CitaResponse> respuesta = citaService.listar(1L, 20L, Rol.ESTILISTA, MARTES);

        assertEquals(1, respuesta.size());
        verify(citaRepository)
                .findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        eq(1L), eq(20L), any(), any());
        verify(citaRepository, never())
                .findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(any(), any(), any());
    }

    @Test
    void estilistaNoPuedeCambiarCitaAjena() {
        Usuario otro = estilista(99L, "Sara", true);
        Cita cita = cita(EstadoCita.CONFIRMADA, otro);
        when(citaRepository.findByIdAndSalonId(50L, 1L)).thenReturn(Optional.of(cita));

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> citaService.cambiarEstado(1L, 20L, Rol.ESTILISTA, 50L,
                        new EstadoCitaRequest(EstadoCita.COMPLETADA)));

        assertEquals(404, ex.getCodigo());
        verify(citaRepository, never()).saveAndFlush(any(Cita.class));
    }

    @Test
    void estilistaNoPuedeCancelarSuCita() {
        Usuario estilista = estilista(20L, "Mateo", true);
        Cita cita = cita(EstadoCita.CONFIRMADA, estilista);
        when(citaRepository.findByIdAndSalonId(50L, 1L)).thenReturn(Optional.of(cita));

        AccionNoPermitidaException ex = assertThrows(AccionNoPermitidaException.class,
                () -> citaService.cambiarEstado(1L, 20L, Rol.ESTILISTA, 50L,
                        new EstadoCitaRequest(EstadoCita.CANCELADA)));

        assertEquals(403, ex.getCodigo());
        verify(citaRepository, never()).saveAndFlush(any(Cita.class));
    }

    @Test
    void rechazaTransicionInvalida() {
        Cita cita = cita(EstadoCita.PENDIENTE, estilista(20L, "Mateo", true));
        when(citaRepository.findByIdAndSalonId(50L, 1L)).thenReturn(Optional.of(cita));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> citaService.cambiarEstado(1L, 99L, Rol.DUENO, 50L,
                        new EstadoCitaRequest(EstadoCita.COMPLETADA)));

        assertEquals(409, ex.getCodigo());
        verify(citaRepository, never()).saveAndFlush(any(Cita.class));
    }

    @Test
    void estilistaPuedeCompletarSuCitaConfirmada() {
        Usuario estilista = estilista(20L, "Mateo", true);
        Cita cita = citaCompleta(EstadoCita.CONFIRMADA, estilista);
        when(citaRepository.findByIdAndSalonId(50L, 1L)).thenReturn(Optional.of(cita));
        when(citaRepository.saveAndFlush(cita)).thenReturn(cita);

        CitaResponse respuesta = citaService.cambiarEstado(1L, 20L, Rol.ESTILISTA, 50L,
                new EstadoCitaRequest(EstadoCita.COMPLETADA));

        assertEquals(EstadoCita.COMPLETADA, respuesta.estado());
        assertEquals(CREACION.plusSeconds(1), respuesta.fechaActualizacion());
        assertTrue(respuesta.fechaActualizacion().isAfter(respuesta.fechaCreacion()));
        verify(citaRepository).saveAndFlush(cita);
    }

    @Test
    void duenoConfirmaReservaPendienteConFechaActualizacionPosterior() {
        Cita cita = citaCompleta(EstadoCita.PENDIENTE, 20L, "Mateo");
        when(citaRepository.findByIdAndSalonId(50L, 1L)).thenReturn(Optional.of(cita));
        when(citaRepository.saveAndFlush(cita)).thenReturn(cita);

        CitaResponse respuesta = citaService.cambiarEstado(1L, 99L, Rol.DUENO, 50L,
                new EstadoCitaRequest(EstadoCita.CONFIRMADA));

        assertEquals(EstadoCita.CONFIRMADA, respuesta.estado());
        assertEquals(CREACION.plusSeconds(1), respuesta.fechaActualizacion());
        verify(citaRepository).saveAndFlush(cita);
    }

    @Test
    void construyeDatosVerificadosDelRecordatorioEnEspanolDeColombia() {
        Cita cita = citaRecordatorio();
        ReflectionTestUtils.setField(cita, "id", 50L);
        when(citaRepository.findByIdAndSalonId(50L, 1L)).thenReturn(Optional.of(cita));

        DatosRecordatorio datos = citaService.datosRecordatorio(1L, 50L);

        assertEquals(50L, datos.citaId());
        assertEquals("Barbería", datos.salon());
        assertEquals("Sara", datos.cliente());
        assertEquals("3102223344", datos.telefonoCliente());
        assertEquals("""
                Servicio: Corte clásico (45 minutos)
                Estilista: Sara Mejía
                Fecha: martes 20 de octubre
                Hora: 10:30 a. m.
                Valor: $35.000
                Dirección: Calle 1, Bogotá""", datos.datos());
    }

    @Test
    void recordatorioDeOtroSalonResponde404() {
        when(citaRepository.findByIdAndSalonId(50L, 2L)).thenReturn(Optional.empty());

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> citaService.datosRecordatorio(2L, 50L));

        assertEquals(404, ex.getCodigo());
    }

    @Test
    void recordatorioDeCitaCompletadaResponde409() {
        Cita cita = citaRecordatorio();
        cita.setEstado(EstadoCita.COMPLETADA);
        when(citaRepository.findByIdAndSalonId(50L, 1L)).thenReturn(Optional.of(cita));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> citaService.datosRecordatorio(1L, 50L));

        assertEquals(409, ex.getCodigo());
    }

    private Cita citaRecordatorio() {
        return new Cita(salon(), servicio(10L, "Corte clásico", 45, 35000, true),
                estilista(20L, "Sara Mejía", true), cliente("Sara", "3102223344"),
                MARTES.atTime(10, 30), MARTES.atTime(11, 15), 35000, EstadoCita.CONFIRMADA,
                OrigenCita.SALON, null, CREACION, CREACION);
    }

    private Salon salon() {
        return new Salon("Barbería", "barberia", "Bogotá", "Calle 1", "3001234567",
                Plan.GRATIS, 10, ConfiguracionSalon.porDefecto(), MARTES.atTime(8, 0));
    }

    private Servicio servicio(Long id, String nombre, int duracion, int precio, boolean activo) {
        Servicio servicio = mock(Servicio.class);
        when(servicio.getId()).thenReturn(id);
        when(servicio.getNombre()).thenReturn(nombre);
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

    private Cliente cliente(String nombre, String telefono) {
        Cliente cliente = mock(Cliente.class);
        when(cliente.getNombre()).thenReturn(nombre);
        when(cliente.getTelefono()).thenReturn(telefono);
        return cliente;
    }

    private CitaRequest request(Long servicioId, Long estilistaId, LocalDateTime inicio) {
        return new CitaRequest("Sara", "3001112233", servicioId, estilistaId, inicio, null);
    }

    private Cita cita(EstadoCita estado, Usuario estilista) {
        return new Cita(null, null, estilista, null, MARTES.atTime(11, 0), MARTES.atTime(11, 45),
                35000, estado, OrigenCita.SALON, null, CREACION, CREACION);
    }

    private Cita citaCompleta(EstadoCita estado, Long estilistaId, String estilistaNombre) {
        return citaCompleta(estado, estilista(estilistaId, estilistaNombre, true));
    }

    private Cita citaCompleta(EstadoCita estado, Usuario estilista) {
        Servicio servicio = servicio(10L, "Corte clásico", 45, 35000, true);
        Cliente cliente = cliente("Sara", "3001112233");
        Cita cita = cita(estado, estilista);
        cita.setServicio(servicio);
        cita.setCliente(cliente);
        return cita;
    }
}
