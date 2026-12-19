package com.devsenior.salon.citas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentCaptor.forClass;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import com.devsenior.salon.clientes.model.Cliente;

import com.devsenior.salon.clientes.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.citas.dto.CrearCitaRequest;
import com.devsenior.salon.citas.dto.ActualizarEstadoCitaRequest;
import com.devsenior.salon.citas.model.Cita;
import com.devsenior.salon.citas.model.EstadoCita;
import com.devsenior.salon.citas.model.OrigenCita;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.citas.repository.CitaRepository;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.servicios.model.Servicio;
import com.devsenior.salon.servicios.repository.ServicioRepository;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

class CitaServiceTest {

    private CitaRepository citaRepository;
    private SalonRepository salonRepository;
    private UsuarioRepository usuarioRepository;
    private ServicioRepository servicioRepository;
    private CitaService citaService;
    private Salon salon;
    private Cliente cliente;
    private Usuario estilista;
    private Servicio servicio;
    private ClienteRepository clienteRepository;

    @BeforeEach
    void setUp() {

        citaRepository = mock(CitaRepository.class);
        salonRepository = mock(SalonRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        servicioRepository = mock(ServicioRepository.class);
        clienteRepository = mock(ClienteRepository.class);

        citaService = new CitaService(
                citaRepository,
                salonRepository,
                usuarioRepository,
                servicioRepository,
                clienteRepository);
        salon = new Salon();
        salon.setId(1L);
        salon.setHoraApertura(LocalTime.of(9, 0));
        salon.setHoraCierre(LocalTime.of(17, 0));
        salon.setAbreDomingos(true);

        cliente = new Cliente();
        cliente.setNombre("Cliente prueba");
        cliente.setTelefono("+15551234567");
        cliente.setSalon(salon);

        estilista = new Usuario();
        estilista.setId(3L);
        estilista.setRol(RolUsuario.ESTILISTA);
        estilista.setSalon(salon);

        servicio = new Servicio();
        servicio.setId(4L);
        servicio.setSalon(salon);
        servicio.setDuracionMinutos(45);
        servicio.setPrecio(35000);

        estilista.setServicios(List.of(servicio));

        when(salonRepository.findById(1L))
                .thenReturn(Optional.of(salon));
        when(clienteRepository.findBySalonIdAndTelefono(1L, "+15551234567"))
                .thenReturn(Optional.of(cliente));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(usuarioRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(estilista));
        when(servicioRepository.findAllById(List.of(4L)))
                .thenReturn(List.of(servicio));
        when(citaRepository.findConflicts(eq(3L), any(LocalDate.class), any(LocalTime.class),
                any(LocalTime.class), any())).thenReturn(List.of());
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(citaRepository.saveAndFlush(any(Cita.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void crearGuardaDuracionYPrecioAcordadoDelServicio() {
        Cita cita = citaService.crearEnLinea(requestAt(LocalTime.of(10, 0)));

        assertEquals(LocalTime.of(10, 45), cita.getHoraFin());
        assertEquals(0, new BigDecimal("35000.00").compareTo(cita.getPrecioAcordado()));
        assertEquals(EstadoCita.PENDIENTE, cita.getEstado());
        assertEquals(OrigenCita.EN_LINEA, cita.getOrigen());
        verify(citaRepository).save(cita);
    }

    @Test
    void crearDesdeSalonConfirmaLaCitaYRegistraSuOrigen() {
        Cita cita = citaService.crearDesdeSalon(requestAt(LocalTime.of(10, 0)),
                new UsuarioAutenticado(8L, "owner@example.com", RolUsuario.DUENO, 1L));

        assertEquals(EstadoCita.CONFIRMADA, cita.getEstado());
        assertEquals(OrigenCita.SALON, cita.getOrigen());
    }

    @Test
    void creaClienteCuandoElTelefonoNoExisteEnElSalonYLoNormaliza() {
        when(clienteRepository.findBySalonIdAndTelefono(1L, "+15551234567")).thenReturn(Optional.empty());

        Cita cita = citaService.crearEnLinea(requestAt(LocalTime.of(10, 0)));
        var clienteGuardado = forClass(Cliente.class);

        verify(clienteRepository).save(clienteGuardado.capture());
        assertEquals(
                "+15551234567",
                clienteGuardado.getValue().getTelefono());

        assertEquals(
                salon,
                clienteGuardado.getValue().getSalon());

    }

    @Test
    void crearUsaElHorarioConfiguradoDelSalonEnElError() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> citaService.crearEnLinea(requestAt(LocalTime.of(8, 30))));

        assertEquals("La cita debe estar dentro del horario 09:00-17:00", exception.getReason());
    }




    @Test
    void crearRechazaUnHorarioOcupadoDelBarbero() {
        when(citaRepository.findConflicts(eq(3L), any(LocalDate.class), any(LocalTime.class),
                any(LocalTime.class), any())).thenReturn(List.of(new Cita()));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> citaService.crearEnLinea(requestAt(LocalTime.of(10, 0))));

        assertEquals("El estilista ya tiene una cita en ese horario", exception.getReason());
        verify(citaRepository, never()).save(any(Cita.class));
    }

    @Test
    void crearRechazaCitasEnDomingo() {

        salon.setAbreDomingos(false);

        CrearCitaRequest request =
                requestAt(LocalTime.of(10, 0));

        LocalDate proximoDomingo =
                LocalDate.now()
                        .with(
                                java.time.temporal.TemporalAdjusters
                                        .next(DayOfWeek.SUNDAY));

        request.setFecha(proximoDomingo);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> citaService.crearEnLinea(request));

        assertEquals(
                "El salón está cerrado los domingos",
                exception.getReason());

        verify(
                citaRepository,
                never())
                .save(any(Cita.class));
    }

    @Test
    void crearRechazaCitasConDuracionFueraDeRango() {
        servicio.setDuracionMinutos(14);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> citaService.crearEnLinea(requestAt(LocalTime.of(10, 0))));

        assertEquals("La duración del servicio debe estar entre 15 y 480 minutos", exception.getReason());
        verify(citaRepository, never()).save(any(Cita.class));
    }

    @Test
    void crearRechazaHoraPasadaEnElDiaActual() {
        CrearCitaRequest request = requestAt(LocalTime.MIDNIGHT);
        request.setFecha(LocalDate.now());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> citaService.crearEnLinea(request));

        assertEquals("No se pueden reservar horarios pasados", exception.getReason());
        verify(citaRepository, never()).save(any(Cita.class));
    }

    @Test
    void duenoPuedeConfirmarReservaPendiente() {

        Cita cita = new Cita();
        cita.setEstado(EstadoCita.PENDIENTE);

        when(citaRepository.findByIdAndSalonId(20L, 1L))
                .thenReturn(Optional.of(cita));

        ActualizarEstadoCitaRequest request =
                new ActualizarEstadoCitaRequest();

        request.setEstado(EstadoCita.CONFIRMADA);

        Cita actualizada = citaService.actualizarEstado(
                20L,
                request,
                new UsuarioAutenticado(
                        8L,
                        "owner@example.com",
                        RolUsuario.DUENO,
                        1L));

        assertEquals(
                EstadoCita.CONFIRMADA,
                actualizada.getEstado());

        verify(citaRepository).saveAndFlush(cita);
    }

    @Test
    void estilistaPuedeCompletarSoloSuCita() {
        Cita cita = new Cita();
        cita.setEstado(EstadoCita.CONFIRMADA);
        when(citaRepository.findByIdAndSalonIdAndEstilistaId(20L, 1L, 3L)).thenReturn(Optional.of(cita));
        ActualizarEstadoCitaRequest request = new ActualizarEstadoCitaRequest();
        request.setEstado(EstadoCita.COMPLETADA);

        Cita actualizada = citaService.actualizarEstado(20L, request,
                new UsuarioAutenticado(3L, "stylist@example.com", RolUsuario.ESTILISTA, 1L));

        assertEquals(EstadoCita.COMPLETADA, actualizada.getEstado());
    }

    @Test
    void estilistaNoPuedeCambiarCitaDeOtroProfesionalYRecibe404() {
        when(citaRepository.findByIdAndSalonIdAndEstilistaId(20L, 1L, 3L)).thenReturn(Optional.empty());
        ActualizarEstadoCitaRequest request = new ActualizarEstadoCitaRequest();
        request.setEstado(EstadoCita.NO_ASISTIO);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> citaService.actualizarEstado(20L, request,
                        new UsuarioAutenticado(3L, "stylist@example.com", RolUsuario.ESTILISTA, 1L)));

        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void estilistaNoPuedeCambiarCitaAUnEstadoNoPermitido() {
        when(citaRepository.findByIdAndSalonIdAndEstilistaId(20L, 1L, 3L))
                .thenReturn(Optional.of(new Cita()));
        ActualizarEstadoCitaRequest request = new ActualizarEstadoCitaRequest();
        request.setEstado(EstadoCita.CANCELADA);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> citaService.actualizarEstado(20L, request,
                        new UsuarioAutenticado(3L, "stylist@example.com", RolUsuario.ESTILISTA, 1L)));

        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    private CrearCitaRequest requestAt(LocalTime start) {
        CrearCitaRequest request = new CrearCitaRequest();
        request.setSalonId(1L);
        request.setClienteTelefono("+1 (555) 123-4567");
        request.setClienteNombre("Cliente prueba");
        request.setEstilistaId(3L);
        request.setServicioIds(List.of(4L));
        request.setFecha(LocalDate.now().plusDays(1));
        request.setHoraInicio(start);
        return request;
    }
}
