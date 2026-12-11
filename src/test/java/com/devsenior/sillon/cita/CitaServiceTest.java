package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteService;

import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.salon.ConfiguracionSalon;

import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;
import com.devsenior.sillon.usuario.Rol;

import com.devsenior.sillon.compartido.excepciones.ReglaNegocioException;
import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepciones.AccionNoPermitidaException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CitaServiceTest {

    private CitaRepository citaRepository;
    private SalonRepository salonRepository;
    private ServicioRepository servicioRepository;
    private UsuarioRepository usuarioRepository;
    private ClienteService clienteService;

    private CitaService citaService;

    private Clock clock;

    private Salon salon;
    private Servicio servicio;
    private Usuario estilista;
    private Cliente cliente;

    private static final Long SALON_ID = 1L;
    private static final Long SERVICIO_ID = 2L;
    private static final Long ESTILISTA_ID = 4L;
    private static final Long DUENO_ID = 3L;
    private static final Long CITA_ID = 10L;

    private static final String SLUG =
            "barberia-la-navaja";

    private static final int PRECIO = 35000;
    private static final int DURACION = 45;

    private static final LocalDateTime INICIO =
            LocalDateTime.of(2026, 12, 8, 10, 0);

    private static final List<EstadoCita> ESTADOS_OCUPADOS =
            List.of(
                    EstadoCita.PENDIENTE,
                    EstadoCita.CONFIRMADA
            );

    @BeforeEach
    void configurar() {

        citaRepository = mock(CitaRepository.class);
        salonRepository = mock(SalonRepository.class);
        servicioRepository = mock(ServicioRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        clienteService = mock(ClienteService.class);

        clock = Clock.fixed(
                Instant.parse("2026-12-07T15:00:00Z"),
                ZoneId.of("America/Bogota")
        );

        citaService = new CitaService(
                citaRepository,
                salonRepository,
                servicioRepository,
                usuarioRepository,
                clienteService,
                new ReglasAgenda(clock),
                new CitaMapper(),
                clock
        );

        salon = mock(Salon.class);
        servicio = mock(Servicio.class);
        estilista = mock(Usuario.class);
        cliente = mock(Cliente.class);

        when(salon.getId()).thenReturn(SALON_ID);

        when(salon.getConfiguracion())
                .thenReturn(ConfiguracionSalon.porDefecto());

        when(servicio.getId()).thenReturn(SERVICIO_ID);
        when(servicio.getNombre()).thenReturn("Corte clásico");
        when(servicio.getPrecio()).thenReturn(PRECIO);

        when(servicio.getDuracionMinutos())
                .thenReturn(DURACION);

        when(servicio.isActivo()).thenReturn(true);

        when(estilista.getId()).thenReturn(ESTILISTA_ID);
        when(estilista.getNombre()).thenReturn("Mateo Gil");
        when(estilista.isActivo()).thenReturn(true);

        when(estilista.ofreceServicio(SERVICIO_ID))
                .thenReturn(true);

        when(cliente.getNombre()).thenReturn("Juliana");
        when(cliente.getTelefono()).thenReturn("3154445566");
    }

    // CI01

    @Test
    void debeCrearCitaConfirmadaConPrecioDelServicio() {

        prepararAgendamientoInterno();
        prepararGuardado();

        CitaResponse resultado = citaService.crearCita(
                SALON_ID,
                crearRequest(INICIO)
        );

        Cita cita = capturarCitaGuardada();

        assertEquals(CITA_ID, resultado.id());

        assertEquals(
                EstadoCita.CONFIRMADA,
                cita.getEstado()
        );

        assertEquals(
                OrigenCita.SALON,
                cita.getOrigen()
        );

        assertEquals(PRECIO, cita.getPrecio());
        assertEquals(PRECIO, resultado.precio());

        assertEquals(INICIO, cita.getInicio());

        assertEquals(
                INICIO.plusMinutes(DURACION),
                cita.getFin()
        );

        assertEquals(
                LocalDateTime.now(clock),
                cita.getFechaCreacion()
        );

        assertEquals(salon, cita.getSalon());
        assertEquals(cliente, cita.getCliente());
        assertEquals(estilista, cita.getEstilista());
        assertEquals(servicio, cita.getServicio());

        verify(clienteService).buscarOCrear(
                "Juliana",
                "3154445566",
                salon
        );
    }

    // CI02

    @Test
    void noDebeGuardarCitaEnElPasado() {

        prepararAgendamientoInterno();

        LocalDateTime inicioPasado =
                LocalDateTime.now(clock).minusMinutes(30);

        assertThrows(
                ReglaNegocioException.class,
                () -> citaService.crearCita(
                        SALON_ID,
                        crearRequest(inicioPasado)
                )
        );

        verificarQueNoGuarda();

        verifyNoInteractions(clienteService);
        verifyNoInteractions(citaRepository);
    }

    // CI03

    @Test
    void noDebeGuardarCitaCuandoExisteCruce() {

        prepararAgendamientoInterno();

        when(citaRepository
                .existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        SALON_ID,
                        ESTILISTA_ID,
                        ESTADOS_OCUPADOS,
                        INICIO.plusMinutes(DURACION),
                        INICIO
                ))
                .thenReturn(true);

        assertThrows(
                ReglaNegocioException.class,
                () -> citaService.crearCita(
                        SALON_ID,
                        crearRequest(INICIO)
                )
        );

        verify(citaRepository)
                .existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        SALON_ID,
                        ESTILISTA_ID,
                        ESTADOS_OCUPADOS,
                        INICIO.plusMinutes(DURACION),
                        INICIO
                );

        verificarQueNoGuarda();

        verifyNoInteractions(clienteService);
    }

    // CI04

    @Test
    void debeRechazarEstilistaQueNoOfreceServicio() {

        prepararAgendamientoInterno();

        when(estilista.ofreceServicio(SERVICIO_ID))
                .thenReturn(false);

        assertThrows(
                ReglaNegocioException.class,
                () -> citaService.crearCita(
                        SALON_ID,
                        crearRequest(INICIO)
                )
        );

        verificarQueNoGuarda();

        verifyNoInteractions(clienteService);
        verifyNoInteractions(citaRepository);
    }

    // CI05

    @Test
    void debeRechazarEstilistaQueModificaCitaAjena() {

        Cita cita = prepararCambioEstado(
                EstadoCita.CONFIRMADA
        );

        Long otroEstilistaId = 99L;

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> citaService.cambiarEstado(
                        SALON_ID,
                        otroEstilistaId,
                        Rol.ESTILISTA,
                        CITA_ID,
                        EstadoCita.COMPLETADA
                )
        );

        assertEquals(
                EstadoCita.CONFIRMADA,
                cita.getEstado()
        );

        verificarQueNoGuarda();
    }

    // CI06

    @Test
    void debeImpedirQueEstilistaCanceleSuCita() {

        Cita cita = prepararCambioEstado(
                EstadoCita.CONFIRMADA
        );

        assertThrows(
                AccionNoPermitidaException.class,
                () -> citaService.cambiarEstado(
                        SALON_ID,
                        ESTILISTA_ID,
                        Rol.ESTILISTA,
                        CITA_ID,
                        EstadoCita.CANCELADA
                )
        );

        assertEquals(
                EstadoCita.CONFIRMADA,
                cita.getEstado()
        );

        verificarQueNoGuarda();
    }

    // CI07

    @Test
    void noDebeGuardarTransicionInvalida() {

        Cita cita = prepararCambioEstado(
                EstadoCita.COMPLETADA
        );

        assertThrows(
                ReglaNegocioException.class,
                () -> citaService.cambiarEstado(
                        SALON_ID,
                        DUENO_ID,
                        Rol.DUENO,
                        CITA_ID,
                        EstadoCita.CONFIRMADA
                )
        );

        assertEquals(
                EstadoCita.COMPLETADA,
                cita.getEstado()
        );

        verificarQueNoGuarda();
    }

    // CI08

    @Test
    void debeCrearReservaPublicaPendiente() {

        when(salonRepository.findBySlug(SLUG))
                .thenReturn(Optional.of(salon));

        prepararServicioYEstilista();
        prepararGuardado();

        CitaResponse resultado = citaService.crearReserva(
                SLUG,
                crearRequest(INICIO)
        );

        Cita cita = capturarCitaGuardada();

        assertEquals(
                EstadoCita.PENDIENTE,
                resultado.estado()
        );

        assertEquals(
                OrigenCita.EN_LINEA,
                resultado.origen()
        );

        assertEquals(
                EstadoCita.PENDIENTE,
                cita.getEstado()
        );

        assertEquals(
                OrigenCita.EN_LINEA,
                cita.getOrigen()
        );

        assertEquals(PRECIO, cita.getPrecio());

        assertEquals(
                INICIO.plusMinutes(DURACION),
                cita.getFin()
        );

        assertEquals(salon, cita.getSalon());

        verify(salonRepository).findBySlug(SLUG);
    }

    // CI09

    @Test
    void debePermitirQueDuenoConfirmeReserva() {

        Cita cita = prepararCambioEstado(
                EstadoCita.PENDIENTE
        );

        cita.setOrigen(OrigenCita.EN_LINEA);

        prepararGuardado();

        CitaResponse resultado = citaService.cambiarEstado(
                SALON_ID,
                DUENO_ID,
                Rol.DUENO,
                CITA_ID,
                EstadoCita.CONFIRMADA
        );

        assertEquals(
                EstadoCita.CONFIRMADA,
                resultado.estado()
        );

        assertEquals(
                EstadoCita.CONFIRMADA,
                cita.getEstado()
        );

        assertEquals(
                LocalDateTime.now(clock),
                cita.getFechaActualizacion()
        );

        assertEquals(PRECIO, resultado.precio());

        verify(citaRepository, times(1))
                .saveAndFlush(cita);
    }

    // CI10

    @Test
    void debePermitirQueEstilistaCompleteSuCita() {

        Cita cita = prepararCambioEstado(
                EstadoCita.CONFIRMADA
        );

        prepararGuardado();

        CitaResponse resultado = citaService.cambiarEstado(
                SALON_ID,
                ESTILISTA_ID,
                Rol.ESTILISTA,
                CITA_ID,
                EstadoCita.COMPLETADA
        );

        assertEquals(
                EstadoCita.COMPLETADA,
                resultado.estado()
        );

        assertEquals(
                EstadoCita.COMPLETADA,
                cita.getEstado()
        );

        assertEquals(
                LocalDateTime.now(clock),
                resultado.fechaActualizacion()
        );

        verify(citaRepository, times(1))
                .saveAndFlush(cita);
    }

    // CI11

    @Test
    void debeRechazarCitaInexistenteODeOtroSalon() {

        when(citaRepository.findCitaByIdAndSalonId(
                CITA_ID,
                SALON_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> citaService.cambiarEstado(
                        SALON_ID,
                        DUENO_ID,
                        Rol.DUENO,
                        CITA_ID,
                        EstadoCita.CANCELADA
                )
        );

        verify(citaRepository)
                .findCitaByIdAndSalonId(
                        CITA_ID,
                        SALON_ID
                );

        verificarQueNoGuarda();
    }

    // Metodos auxiliares

    private CitaRequest crearRequest(LocalDateTime inicio) {

        return new CitaRequest(
                "Juliana",
                "3154445566",
                SERVICIO_ID,
                ESTILISTA_ID,
                inicio,
                "Cita de prueba"
        );
    }

    private void prepararAgendamientoInterno() {

        when(salonRepository.findById(SALON_ID))
                .thenReturn(Optional.of(salon));

        prepararServicioYEstilista();
    }

    private void prepararServicioYEstilista() {

        when(servicioRepository.findByIdAndSalonId(
                SERVICIO_ID,
                SALON_ID
        )).thenReturn(Optional.of(servicio));

        when(usuarioRepository.findByIdAndSalonIdAndRol(
                ESTILISTA_ID,
                SALON_ID,
                Rol.ESTILISTA
        )).thenReturn(Optional.of(estilista));

        when(clienteService.buscarOCrear(
                "Juliana",
                "3154445566",
                salon
        )).thenReturn(cliente);
    }

    private void prepararGuardado() {

        when(citaRepository.saveAndFlush(any(Cita.class)))
                .thenAnswer(invocacion -> {

                    Cita cita = invocacion.getArgument(0);

                    if (cita.getId() == null) {
                        cita.setId(CITA_ID);
                    }

                    return cita;
                });
    }

    private Cita capturarCitaGuardada() {

        ArgumentCaptor<Cita> captor =
                ArgumentCaptor.forClass(Cita.class);

        verify(citaRepository, times(1))
                .saveAndFlush(captor.capture());

        return captor.getValue();
    }

    private Cita prepararCambioEstado(EstadoCita estado) {

        Cita cita = new Cita(
                INICIO,
                INICIO.plusMinutes(DURACION),
                PRECIO,
                estado,
                OrigenCita.SALON,
                "Cita de prueba",
                salon,
                cliente,
                estilista,
                servicio,
                LocalDateTime.now(clock).minusDays(1)
        );

        cita.setId(CITA_ID);

        when(citaRepository.findCitaByIdAndSalonId(
                CITA_ID,
                SALON_ID
        )).thenReturn(Optional.of(cita));

        return cita;
    }

    private void verificarQueNoGuarda() {

        verify(citaRepository, never())
                .saveAndFlush(any(Cita.class));

        verify(citaRepository, never())
                .save(any(Cita.class));
    }
}