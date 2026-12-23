package com.devsenior.sillon.cita.service;

import com.devsenior.sillon.cita.dto.DatosRecordatorioCita;
import com.devsenior.sillon.cita.dto.RespuestaCita;
import com.devsenior.sillon.cita.dto.SolicitudCita;
import com.devsenior.sillon.cita.mapper.CitaMapper;
import com.devsenior.sillon.cita.model.Cita;
import com.devsenior.sillon.cita.model.EstadoCita;
import com.devsenior.sillon.cita.model.OrigenCita;
import com.devsenior.sillon.cita.repository.CitaRepository;
import com.devsenior.sillon.cliente.model.Cliente;
import com.devsenior.sillon.cliente.service.ClienteService;
import com.devsenior.sillon.compartido.excepcion.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    // Jueves 2026-12-10 09:00 America/Bogota
    private static final Clock RELOJ_FIJO = Clock.fixed(
            LocalDateTime.of(2026, 12, 10, 9, 0).atZone(ZONA_BOGOTA).toInstant(),
            ZONA_BOGOTA
    );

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
    private Salon salon;
    private Servicio servicio;
    private Usuario estilista;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        citaService = new CitaService(
                citaRepository,
                salonRepository,
                servicioRepository,
                usuarioRepository,
                clienteService,
                new ReglasAgenda(),
                new CitaMapper(),
                RELOJ_FIJO
        );

        salon = new Salon();
        salon.setId(1L);
        salon.setNombre("Salón Central");
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());

        servicio = new Servicio();
        servicio.setId(10L);
        servicio.setSalon(salon);
        servicio.setNombre("Corte clásico");
        servicio.setDuracionMinutos(45);
        servicio.setPrecio(30000);
        servicio.setActivo(true);

        estilista = new Usuario();
        estilista.setId(20L);
        estilista.setSalon(salon);
        estilista.setNombre("Ana Gómez");
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setServicios(Set.of(servicio));

        cliente = new Cliente();
        cliente.setId(30L);
        cliente.setSalon(salon);
        cliente.setNombre("Laura Ruiz");
        cliente.setTelefono("+573001112233");
    }

    @Test
    void crearCitaSalonDebeGuardarConfirmadaConOrigenSalonYPrecioCongelado() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 10, 0);
        SolicitudCita solicitud = new SolicitudCita(
                "Laura Ruiz", "+57 300 111 2233", 10L, 20L, inicio, "  Corte puntual  ");

        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));
        when(citaRepository.existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                1L, 20L, List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA), inicio.plusMinutes(45), inicio))
                .thenReturn(false);
        when(clienteService.buscarOCrear(salon, "Laura Ruiz", "+57 300 111 2233")).thenReturn(cliente);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            c.setId(100L);
            return c;
        });

        RespuestaCita respuesta = citaService.crearCitaSalon(1L, solicitud);

        ArgumentCaptor<Cita> captor = ArgumentCaptor.forClass(Cita.class);
        verify(citaRepository).save(captor.capture());
        Cita guardada = captor.getValue();

        assertEquals(EstadoCita.CONFIRMADA, guardada.getEstado());
        assertEquals(OrigenCita.SALON, guardada.getOrigen());
        assertEquals(30000, guardada.getPrecio());
        assertEquals(inicio.plusMinutes(45), guardada.getFin());
        assertEquals("Corte puntual", guardada.getNota());
        assertEquals(100L, respuesta.id());
        assertEquals(EstadoCita.CONFIRMADA, respuesta.estado());
        assertEquals(OrigenCita.SALON, respuesta.origen());
    }

    @Test
    void reservarEnLineaPorSlugDebeGuardarPendienteConOrigenEnLinea() {
        salon.setSlug("salon-central");
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 10, 0);
        SolicitudCita solicitud = new SolicitudCita(
                "Laura Ruiz", "+57 300 111 2233", 10L, 20L, inicio, null);

        when(salonRepository.findBySlug("salon-central")).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));
        when(citaRepository.existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                1L, 20L, List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA), inicio.plusMinutes(45), inicio))
                .thenReturn(false);
        when(clienteService.buscarOCrear(salon, "Laura Ruiz", "+57 300 111 2233")).thenReturn(cliente);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            c.setId(200L);
            return c;
        });

        RespuestaCita respuesta = citaService.reservarEnLineaPorSlug("salon-central", solicitud);

        assertEquals(200L, respuesta.id());
        assertEquals(EstadoCita.PENDIENTE, respuesta.estado());
        assertEquals(OrigenCita.EN_LINEA, respuesta.origen());
    }

    @Test
    void reservarEnLineaPorSlugInexistenteDebeLanzar404() {
        SolicitudCita solicitud = new SolicitudCita(
                "Laura Ruiz", "+57 300 111 2233", 10L, 20L, LocalDateTime.of(2026, 12, 10, 10, 0), null);
        when(salonRepository.findBySlug("no-existe")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> citaService.reservarEnLineaPorSlug("no-existe", solicitud));
    }

    @Test
    void reservarEnLineaDebeGuardarPendienteConOrigenEnLinea() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 11, 0);
        SolicitudCita solicitud = new SolicitudCita(
                "Laura Ruiz", "3001112233", 10L, 20L, inicio, "   ");

        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));
        when(citaRepository.existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                1L, 20L, List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA), inicio.plusMinutes(45), inicio))
                .thenReturn(false);
        when(clienteService.buscarOCrear(salon, "Laura Ruiz", "3001112233")).thenReturn(cliente);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        RespuestaCita respuesta = citaService.reservarEnLinea(1L, solicitud);

        assertEquals(EstadoCita.PENDIENTE, respuesta.estado());
        assertEquals(OrigenCita.EN_LINEA, respuesta.origen());
        assertNull(respuesta.nota());
    }

    @Test
    void agendarDebeLanzar404SiServicioNoExisteEnElSalon() {
        SolicitudCita solicitud = new SolicitudCita(
                "Laura", "3001112233", 99L, 20L, LocalDateTime.of(2026, 12, 10, 10, 0), null);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> citaService.crearCitaSalon(1L, solicitud));
        verify(usuarioRepository, never()).findByIdAndSalonIdAndRol(any(), any(), any());
    }

    @Test
    void agendarDebeLanzar409SiServicioEstaInactivo() {
        servicio.setActivo(false);
        SolicitudCita solicitud = new SolicitudCita(
                "Laura", "3001112233", 10L, 20L, LocalDateTime.of(2026, 12, 10, 10, 0), null);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));

        assertThrows(ReglaDeNegocioException.class, () -> citaService.crearCitaSalon(1L, solicitud));
        verify(usuarioRepository, never()).findByIdAndSalonIdAndRol(any(), any(), any());
    }

    @Test
    void agendarDebeLanzar404SiEstilistaNoExisteEnElSalon() {
        SolicitudCita solicitud = new SolicitudCita(
                "Laura", "3001112233", 10L, 99L, LocalDateTime.of(2026, 12, 10, 10, 0), null);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(99L, 1L, Rol.ESTILISTA)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> citaService.crearCitaSalon(1L, solicitud));
        verify(citaRepository, never()).save(any());
    }

    @Test
    void agendarDebeLanzar409SiEstilistaEstaInactivoONoOfreceServicio() {
        estilista.setActivo(false);
        SolicitudCita solicitud = new SolicitudCita(
                "Laura", "3001112233", 10L, 20L, LocalDateTime.of(2026, 12, 10, 10, 0), null);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));

        assertThrows(ReglaDeNegocioException.class, () -> citaService.crearCitaSalon(1L, solicitud));

        estilista.setActivo(true);
        estilista.setServicios(Set.of());
        assertThrows(ReglaDeNegocioException.class, () -> citaService.crearCitaSalon(1L, solicitud));
    }

    @Test
    void agendarDebeLanzar409SiCitaEstaEnElPasado() {
        LocalDateTime pasado = LocalDateTime.of(2026, 12, 10, 8, 30); // reloj fijo es 09:00
        SolicitudCita solicitud = new SolicitudCita("Laura", "3001112233", 10L, 20L, pasado, null);

        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));

        assertThrows(ReglaDeNegocioException.class, () -> citaService.crearCitaSalon(1L, solicitud));
        verify(citaRepository, never()).existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                any(), any(), any(), any(), any());
    }

    @Test
    void agendarDebeLanzar409SiIncumpleHorarioDelSalon() {
        LocalDateTime fueraDeHorario = LocalDateTime.of(2026, 12, 10, 18, 30); // +45m = 19:15 > 19:00
        SolicitudCita solicitud = new SolicitudCita("Laura", "3001112233", 10L, 20L, fueraDeHorario, null);

        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));

        assertThrows(ReglaDeNegocioException.class, () -> citaService.crearCitaSalon(1L, solicitud));
        verify(citaRepository, never()).existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                any(), any(), any(), any(), any());
    }

    @Test
    void agendarDebeLanzar409SiHayCruceConOtraCitaDelEstilista() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 10, 0);
        SolicitudCita solicitud = new SolicitudCita("Laura", "3001112233", 10L, 20L, inicio, null);

        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(estilista));
        when(citaRepository.existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                1L, 20L, List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA), inicio.plusMinutes(45), inicio))
                .thenReturn(true);

        assertThrows(ReglaDeNegocioException.class, () -> citaService.crearCitaSalon(1L, solicitud));
        verify(clienteService, never()).buscarOCrear(any(), any(), any());
        verify(citaRepository, never()).save(any());
    }

    @Test
    void listarPorDiaDuenoVeTodasLasCitasDelSalonYUsaHoySiFechaEsNull() {
        LocalDate hoy = LocalDate.of(2026, 12, 10);
        Cita cita = crearCitaEntidad(100L, EstadoCita.CONFIRMADA, estilista);

        when(citaRepository.findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                1L, hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(cita));

        List<RespuestaCita> resultado = citaService.listarPorDia(1L, 99L, Rol.DUENO, null);

        assertEquals(1, resultado.size());
        assertEquals(100L, resultado.get(0).id());
        verify(citaRepository, never()).findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                any(), any(), any(), any());
    }

    @Test
    void listarPorDiaEstilistaSoloVeSusPropiasCitas() {
        LocalDate fecha = LocalDate.of(2026, 12, 12);
        Cita cita = crearCitaEntidad(101L, EstadoCita.PENDIENTE, estilista);

        when(citaRepository.findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                1L, 20L, fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(cita));

        List<RespuestaCita> resultado = citaService.listarPorDia(1L, 20L, Rol.ESTILISTA, fecha);

        assertEquals(1, resultado.size());
        assertEquals(101L, resultado.get(0).id());
        verify(citaRepository, never()).findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                any(), any(), any());
    }

    @Test
    void cambiarEstadoDebeGuardarConSaveAndFlushCuandoTransicionEsValida() {
        Cita cita = crearCitaEntidad(100L, EstadoCita.PENDIENTE, estilista);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));
        when(citaRepository.saveAndFlush(cita)).thenReturn(cita);

        RespuestaCita respuesta = citaService.cambiarEstado(1L, 100L, 99L, Rol.DUENO, EstadoCita.CONFIRMADA);

        assertEquals(EstadoCita.CONFIRMADA, respuesta.estado());
        verify(citaRepository).saveAndFlush(cita);
        verify(citaRepository, never()).save(any());
    }

    @Test
    void cambiarEstadoDebeLanzar404SiCitaNoPerteneceAlSalon() {
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () ->
                citaService.cambiarEstado(1L, 100L, 99L, Rol.DUENO, EstadoCita.CONFIRMADA));
    }

    @Test
    void cambiarEstadoConEstilistaDebeLanzar404SiCitaEsDeOtroEstilista() {
        Usuario otroEstilista = new Usuario();
        otroEstilista.setId(21L);
        Cita cita = crearCitaEntidad(100L, EstadoCita.CONFIRMADA, otroEstilista);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));

        assertThrows(RecursoNoEncontradoException.class, () ->
                citaService.cambiarEstado(1L, 100L, 20L, Rol.ESTILISTA, EstadoCita.COMPLETADA));
    }

    @Test
    void cambiarEstadoConEstilistaDebeLanzar403SiDestinoNoEsCompletadaONoAsistio() {
        Cita cita = crearCitaEntidad(100L, EstadoCita.CONFIRMADA, estilista);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));

        assertThrows(AccionNoPermitidaException.class, () ->
                citaService.cambiarEstado(1L, 100L, 20L, Rol.ESTILISTA, EstadoCita.CANCELADA));
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void cambiarEstadoDebeLanzar409SiTransicionEsInvalida() {
        Cita cita = crearCitaEntidad(100L, EstadoCita.CONFIRMADA, estilista);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));

        assertThrows(ReglaDeNegocioException.class, () ->
                citaService.cambiarEstado(1L, 100L, 99L, Rol.DUENO, EstadoCita.PENDIENTE));
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void obtenerDatosRecordatorioDebeFormatearDatosVerificadosParaCitaConfirmada() {
        salon.setDireccion("Calle 10 # 43-20");
        salon.setCiudad("Medellín");
        estilista.setNombre("Sara Mejía");

        Cita cita = crearCitaEntidad(100L, EstadoCita.CONFIRMADA, estilista);
        cita.setInicio(LocalDateTime.of(2026, 10, 20, 10, 30));
        cita.setFin(LocalDateTime.of(2026, 10, 20, 11, 15));
        cita.setPrecio(35000);
        when(citaRepository.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(cita));

        DatosRecordatorioCita resultado = citaService.obtenerDatosRecordatorio(1L, 100L);

        assertEquals("Salón Central", resultado.nombreSalon());
        assertEquals("Laura Ruiz", resultado.nombreCliente());
        assertEquals("+573001112233", resultado.telefonoCliente());
        assertEquals("""
                Servicio: Corte clásico (45 minutos)
                Estilista: Sara Mejía
                Fecha: martes 20 de octubre
                Hora: 10:30 a. m.
                Valor: $35.000
                Dirección: Calle 10 # 43-20, Medellín""", resultado.datos());
        assertTrue(resultado.datos().contains("10:30 a. m."));
        assertFalse(resultado.datos().contains("\u00A0"));
        assertFalse(resultado.datos().contains("\u202F"));
    }

    @Test
    void obtenerDatosRecordatorioDebePermitirCitaPendienteYNormalizarHoraTarde() {
        salon.setDireccion("Carrera 45 # 12-30");
        salon.setCiudad("Bogotá");

        Cita cita = crearCitaEntidad(101L, EstadoCita.PENDIENTE, estilista);
        cita.setInicio(LocalDateTime.of(2026, 12, 10, 15, 5));
        cita.setFin(LocalDateTime.of(2026, 12, 10, 15, 50));
        when(citaRepository.findByIdAndSalonId(101L, 1L)).thenReturn(Optional.of(cita));

        DatosRecordatorioCita resultado = citaService.obtenerDatosRecordatorio(1L, 101L);

        assertTrue(resultado.datos().contains("Hora: 3:05 p. m."));
        assertFalse(resultado.datos().contains("\u00A0"));
        assertFalse(resultado.datos().contains("\u202F"));
    }

    @Test
    void obtenerDatosRecordatorioDebeLanzar409ParaEstadosNoPendienteNiConfirmada() {
        for (EstadoCita estado : List.of(EstadoCita.COMPLETADA, EstadoCita.CANCELADA, EstadoCita.NO_ASISTIO)) {
            Cita cita = crearCitaEntidad(102L, estado, estilista);
            when(citaRepository.findByIdAndSalonId(102L, 1L)).thenReturn(Optional.of(cita));

            assertThrows(ReglaDeNegocioException.class, () ->
                    citaService.obtenerDatosRecordatorio(1L, 102L));
        }
    }

    @Test
    void obtenerDatosRecordatorioDebeLanzar404SiCitaNoExisteOEsDeOtroSalon() {
        when(citaRepository.findByIdAndSalonId(999L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () ->
                citaService.obtenerDatosRecordatorio(1L, 999L));
    }

    private Cita crearCitaEntidad(Long id, EstadoCita estado, Usuario estilistaCita) {
        Cita cita = new Cita();
        cita.setId(id);
        cita.setSalon(salon);
        cita.setServicio(servicio);
        cita.setEstilista(estilistaCita);
        cita.setCliente(cliente);
        cita.setInicio(LocalDateTime.of(2026, 12, 10, 10, 0));
        cita.setFin(LocalDateTime.of(2026, 12, 10, 10, 45));
        cita.setEstado(estado);
        cita.setOrigen(OrigenCita.SALON);
        cita.setPrecio(30000);
        return cita;
    }
}
