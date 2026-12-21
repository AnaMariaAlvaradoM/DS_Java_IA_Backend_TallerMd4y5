package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;
import com.devsenior.sillon.cita.dto.DatosCitaVerificada;
import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteService;
import com.devsenior.sillon.compartido.excepcion.AccesoDenegadoException;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    // 2026-12-02 10:00:00 America/Bogota (miércoles)
    private static final Clock RELOJ_FIJO = Clock.fixed(
            Instant.parse("2026-12-02T15:00:00Z"),
            ZoneId.of("America/Bogota")
    );

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private ClienteService clienteService;

    private CitaService citaService;

    @BeforeEach
    void setUp() {
        citaService = new CitaService(
                citaRepository,
                servicioRepository,
                usuarioRepository,
                salonRepository,
                clienteService,
                new ReglasAgenda(),
                new CitaMapper(),
                RELOJ_FIJO
        );
    }

    @Test
    void agendaCitaValidaComoConfirmadaYCongelaPrecioDelServicio() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 45, 35000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);

        LocalDateTime inicio = LocalDateTime.of(2026, 12, 2, 14, 0);
        CitaRequest request = new CitaRequest("Luis", "300 111 2233", 10L, 20L, inicio, "  Sin máquina  ");

        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(citaRepository.findCitasQueSeCruzan(eq(1L), eq(20L), anyCollection(), eq(inicio), eq(inicio.plusMinutes(45))))
                .thenReturn(List.of());
        when(clienteService.buscarOCrear(salon, "Luis", "300 111 2233")).thenReturn(cliente);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            c.setId(100L);
            return c;
        });

        CitaResponse respuesta = citaService.agendarDesdeSalon(1L, request);

        ArgumentCaptor<Cita> captor = ArgumentCaptor.forClass(Cita.class);
        verify(citaRepository).save(captor.capture());
        Cita guardada = captor.getValue();

        assertEquals(EstadoCita.CONFIRMADA, guardada.getEstado());
        assertEquals(OrigenCita.SALON, guardada.getOrigen());
        assertEquals(35000, guardada.getPrecio());
        assertEquals(inicio.plusMinutes(45), guardada.getFin());
        assertEquals("Sin máquina", guardada.getNota());
        assertEquals(LocalDateTime.of(2026, 12, 2, 10, 0), guardada.getFechaCreacion());

        // Si el precio del servicio cambia después, la cita conserva el suyo
        servicio.setPrecio(50000);
        assertEquals(35000, respuesta.precio());
        assertEquals(100L, respuesta.id());
        assertEquals(EstadoCita.CONFIRMADA, respuesta.estado());
    }

    @Test
    void rechazaCitaEnElPasadoSinGuardar() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));

        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));

        LocalDateTime pasado = LocalDateTime.of(2026, 12, 2, 9, 30); // RELOJ_FIJO es 10:00
        CitaRequest request = new CitaRequest("Luis", "3001112233", 10L, 20L, pasado, null);

        assertThrows(ConflictoException.class, () -> citaService.agendarDesdeSalon(1L, request));
        verify(citaRepository, never()).save(any());
    }

    @Test
    void rechazaCitaConCruceDeHorarioSinGuardar() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 2, 15, 0);

        Cita existente = new Cita();
        existente.setId(50L);
        existente.setInicio(LocalDateTime.of(2026, 12, 2, 14, 45));
        existente.setFin(LocalDateTime.of(2026, 12, 2, 15, 15));

        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(citaRepository.findCitasQueSeCruzan(eq(1L), eq(20L), anyCollection(), eq(inicio), eq(inicio.plusMinutes(30))))
                .thenReturn(List.of(existente));

        CitaRequest request = new CitaRequest("Luis", "3001112233", 10L, 20L, inicio, null);

        assertThrows(ConflictoException.class, () -> citaService.agendarDesdeSalon(1L, request));
        verify(citaRepository, never()).save(any());
    }

    @Test
    void rechazaCuandoEstilistaNoOfreceElServicio() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Servicio otroServicio = crearServicio(11L, "Tinte", 90, 90000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(otroServicio));

        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));

        CitaRequest request = new CitaRequest("Luis", "3001112233", 10L, 20L, LocalDateTime.of(2026, 12, 2, 15, 0), null);

        assertThrows(ConflictoException.class, () -> citaService.agendarDesdeSalon(1L, request));
        verify(citaRepository, never()).save(any());
    }

    @Test
    void lanza404SiEstilistaTocaCitaAjena() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario otroEstilista = crearEstilista(21L, "Pedro", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);

        Cita cita = crearCita(100L, EstadoCita.CONFIRMADA, salon, cliente, otroEstilista, servicio);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));

        UsuarioPrincipal estilistaPrincipal = crearPrincipal(20L, 1L, Rol.ESTILISTA);

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> citaService.cambiarEstado(estilistaPrincipal, 100L, EstadoCita.COMPLETADA)
        );
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void lanza403SiEstilistaIntentaCancelarCitaPropia() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);

        Cita cita = crearCita(100L, EstadoCita.CONFIRMADA, salon, cliente, estilista, servicio);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));

        UsuarioPrincipal estilistaPrincipal = crearPrincipal(20L, 1L, Rol.ESTILISTA);

        assertThrows(
                AccesoDenegadoException.class,
                () -> citaService.cambiarEstado(estilistaPrincipal, 100L, EstadoCita.CANCELADA)
        );
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void rechazaTransicionNoPermitidaSinGuardar() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);

        Cita cita = crearCita(100L, EstadoCita.COMPLETADA, salon, cliente, estilista, servicio);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));

        UsuarioPrincipal duenoPrincipal = crearPrincipal(1L, 1L, Rol.DUENO);

        assertThrows(
                ConflictoException.class,
                () -> citaService.cambiarEstado(duenoPrincipal, 100L, EstadoCita.CANCELADA)
        );
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void cambiaEstadoValidoYGuardaConSaveAndFlush() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);

        Cita cita = crearCita(100L, EstadoCita.CONFIRMADA, salon, cliente, estilista, servicio);
        cita.setFechaCreacion(LocalDateTime.of(2026, 12, 1, 8, 0));
        cita.setFechaActualizacion(LocalDateTime.of(2026, 12, 1, 8, 0));
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));
        when(citaRepository.saveAndFlush(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioPrincipal estilistaPrincipal = crearPrincipal(20L, 1L, Rol.ESTILISTA);

        CitaResponse respuesta = citaService.cambiarEstado(estilistaPrincipal, 100L, EstadoCita.COMPLETADA);

        assertEquals(EstadoCita.COMPLETADA, respuesta.estado());
        assertEquals(LocalDateTime.of(2026, 12, 2, 10, 0), respuesta.fechaActualizacion());
        verify(citaRepository).saveAndFlush(cita);
    }

    @Test
    void aseguraFechaActualizacionPosteriorCuandoSeConfirmaEnElMismoSegundoDeCreacion() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);

        Cita cita = crearCita(100L, EstadoCita.PENDIENTE, salon, cliente, estilista, servicio);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));
        when(citaRepository.saveAndFlush(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioPrincipal duenoPrincipal = crearPrincipal(1L, 1L, Rol.DUENO);

        CitaResponse respuesta = citaService.cambiarEstado(duenoPrincipal, 100L, EstadoCita.CONFIRMADA);

        assertEquals(EstadoCita.CONFIRMADA, respuesta.estado());
        assertEquals(LocalDateTime.of(2026, 12, 2, 10, 0, 1), respuesta.fechaActualizacion());
        verify(citaRepository).saveAndFlush(cita);
    }

    @Test
    void listaCitasDelDiaSegunRol() {
        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);
        Cita cita = crearCita(100L, EstadoCita.CONFIRMADA, salon, cliente, estilista, servicio);

        LocalDate hoy = LocalDate.of(2026, 12, 2);
        LocalDateTime desde = hoy.atStartOfDay();
        LocalDateTime hasta = hoy.atTime(LocalTime.MAX);

        when(citaRepository.findBySalonIdAndEstilistaIdAndInicioBetweenOrderByInicioAsc(1L, 20L, desde, hasta))
                .thenReturn(List.of(cita));

        UsuarioPrincipal estilistaPrincipal = crearPrincipal(20L, 1L, Rol.ESTILISTA);
        List<CitaResponse> resultado = citaService.listarPorDia(estilistaPrincipal, null);

        assertEquals(1, resultado.size());
        assertEquals(100L, resultado.get(0).id());
        verify(citaRepository).findBySalonIdAndEstilistaIdAndInicioBetweenOrderByInicioAsc(1L, 20L, desde, hasta);
        verify(citaRepository, never()).findBySalonIdAndInicioBetweenOrderByInicioAsc(any(), any(), any());
    }

    @Test
    void obtieneDatosParaRecordatorioEnCitaPendienteOConfirmada() {
        Salon salon = crearSalon(1L);
        salon.setNombre("Barbería La Navaja");
        salon.setDireccion("Calle 10 # 43-20");
        salon.setCiudad("Medellín");
        Servicio servicio = crearServicio(10L, "Corte clásico", 45, 35000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);

        Cita pendiente = crearCita(100L, EstadoCita.PENDIENTE, salon, cliente, estilista, servicio);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(pendiente));

        DatosCitaVerificada datos = citaService.obtenerCitaParaRecordatorio(1L, 100L);

        assertEquals(100L, datos.citaId());
        assertEquals("Barbería La Navaja", datos.salonNombre());
        assertEquals("Calle 10 # 43-20", datos.salonDireccion());
        assertEquals("Medellín", datos.salonCiudad());
        assertEquals("Luis", datos.clienteNombre());
        assertEquals("3001112233", datos.clienteTelefono());
        assertEquals("Corte clásico", datos.servicioNombre());
        assertEquals(45, datos.duracionMinutos());
        assertEquals("Ana", datos.estilistaNombre());
        assertEquals(35000, datos.precio());

        Cita confirmada = crearCita(103L, EstadoCita.CONFIRMADA, salon, cliente, estilista, servicio);
        when(citaRepository.findByIdAndSalonId(103L, 1L)).thenReturn(Optional.of(confirmada));

        DatosCitaVerificada datosConfirmada = citaService.obtenerCitaParaRecordatorio(1L, 103L);
        assertEquals(103L, datosConfirmada.citaId());
        assertEquals("Barbería La Navaja", datosConfirmada.salonNombre());
    }

    @Test
    void rechazaDatosParaRecordatorioCuandoCitaNoExisteOEstaEnEstadoFinal() {
        when(citaRepository.findByIdAndSalonId(999L, 1L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> citaService.obtenerCitaParaRecordatorio(1L, 999L));

        Salon salon = crearSalon(1L);
        Servicio servicio = crearServicio(10L, "Corte", 30, 30000, true, salon);
        Usuario estilista = crearEstilista(20L, "Ana", true, salon, Set.of(servicio));
        Cliente cliente = crearCliente(30L, "Luis", "3001112233", salon);

        Cita completada = crearCita(101L, EstadoCita.COMPLETADA, salon, cliente, estilista, servicio);
        when(citaRepository.findByIdAndSalonId(101L, 1L)).thenReturn(Optional.of(completada));
        assertThrows(ConflictoException.class, () -> citaService.obtenerCitaParaRecordatorio(1L, 101L));

        Cita cancelada = crearCita(102L, EstadoCita.CANCELADA, salon, cliente, estilista, servicio);
        when(citaRepository.findByIdAndSalonId(102L, 1L)).thenReturn(Optional.of(cancelada));
        assertThrows(ConflictoException.class, () -> citaService.obtenerCitaParaRecordatorio(1L, 102L));
    }

    private Salon crearSalon(Long id) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setPlan(Plan.GRATIS);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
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

    private Usuario crearEstilista(Long id, String nombre, boolean activo, Salon salon, Set<Servicio> servicios) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNombre(nombre);
        usuario.setRol(Rol.ESTILISTA);
        usuario.setActivo(activo);
        usuario.setSalon(salon);
        usuario.setServicios(servicios);
        return usuario;
    }

    private Cliente crearCliente(Long id, String nombre, String telefono, Salon salon) {
        Cliente cliente = new Cliente();
        cliente.setId(id);
        cliente.setNombre(nombre);
        cliente.setTelefono(telefono);
        cliente.setSalon(salon);
        return cliente;
    }

    private Cita crearCita(
            Long id,
            EstadoCita estado,
            Salon salon,
            Cliente cliente,
            Usuario estilista,
            Servicio servicio
    ) {
        Cita cita = new Cita();
        cita.setId(id);
        cita.setInicio(LocalDateTime.of(2026, 12, 2, 14, 0));
        cita.setFin(LocalDateTime.of(2026, 12, 2, 14, 30));
        cita.setPrecio(servicio.getPrecio());
        cita.setEstado(estado);
        cita.setOrigen(OrigenCita.SALON);
        cita.setSalon(salon);
        cita.setCliente(cliente);
        cita.setEstilista(estilista);
        cita.setServicio(servicio);
        cita.setFechaCreacion(LocalDateTime.of(2026, 12, 2, 10, 0));
        cita.setFechaActualizacion(LocalDateTime.of(2026, 12, 2, 10, 0));
        return cita;
    }

    private UsuarioPrincipal crearPrincipal(Long userId, Long salonId, Rol rol) {
        return new UsuarioPrincipal(userId, salonId, "user@salon.co", "hash", rol, true);
    }
}
