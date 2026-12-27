package com.devsenior.sillon.cita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.AdditionalAnswers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteServicio;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CitaServicioTest {

    /** Martes, 3:00 p. m. en Colombia; en un servidor en UTC ya son las 8:00 p. m. */
    private static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-10-20T20:00:00Z"), ZoneId.of("America/Bogota"));
    private static final LocalDate HOY = LocalDate.of(2026, 10, 20);
    private static final LocalDateTime AHORA = HOY.atTime(15, 0);

    @Mock
    private CitaRepository citaRepository;
    @Mock
    private SalonRepository salonRepository;
    @Mock
    private ServicioRepository servicioRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ClienteServicio clienteServicio;

    private final Salon salon = conId(new Salon("Barbería La Navaja", "barberia-la-navaja", "Medellín",
            "Calle 10 # 43-20", "6045551234", 10, AHORA), 1L);
    private final Servicio corte = conId(new Servicio("Corte clásico", null, 45, 35000, true, salon), 7L);
    private final Usuario camilo = conId(new Usuario("Camilo Ríos", "camilo@navaja.co", "x", Rol.DUENO, salon), 2L);
    private final Usuario mateo = conId(new Usuario("Mateo Gil", "mateo@navaja.co", "x", Rol.ESTILISTA, salon), 3L);
    private final Usuario sara = conId(new Usuario("Sara Mejía", "sara@navaja.co", "x", Rol.ESTILISTA, salon), 4L);
    private final Cliente valentina = new Cliente("Valentina Ruiz", "3001112233", salon);

    private CitaServicio citaServicio;

    @BeforeEach
    void preparar() {
        citaServicio = new CitaServicio(citaRepository, salonRepository, servicioRepository, usuarioRepository,
                clienteServicio, new ReglasAgenda(), RELOJ);
        mateo.setServicios(List.of(corte));
        lenient().when(salonRepository.buscarConBloqueo(1L)).thenReturn(Optional.of(salon));
        lenient().when(servicioRepository.findByIdAndSalonId(7L, 1L)).thenReturn(Optional.of(corte));
        lenient().when(usuarioRepository.findByIdAndSalonIdAndRol(3L, 1L, Rol.ESTILISTA))
                .thenReturn(Optional.of(mateo));
    }

    @Test
    void aLas3SePuedeAgendarParaLas5AunqueElServidorEsteEnUtc() {
        when(clienteServicio.buscarOCrear(salon, "Valentina Ruiz", "300 111 2233")).thenReturn(valentina);
        when(citaRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());

        CitaRespuesta cita = citaServicio.agendarDesdeSalon(1L, peticion(HOY.atTime(17, 0)));

        assertThat(cita.estado()).isEqualTo(EstadoCita.CONFIRMADA);
        assertThat(cita.origen()).isEqualTo(OrigenCita.SALON);
        assertThat(cita.fin()).isEqualTo(HOY.atTime(17, 45));
        assertThat(cita.precio()).isEqualTo(35000);
        assertThat(cita.fechaCreacion()).isEqualTo(AHORA);
        verify(citaRepository).existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(1L, 3L,
                List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA), HOY.atTime(17, 45), HOY.atTime(17, 0));
    }

    @Test
    void laCitaConservaElPrecioSiElServicioSube() {
        Cita cita = cita(mateo, EstadoCita.CONFIRMADA);

        corte.setPrecio(40000);

        assertThat(cita.getPrecio()).isEqualTo(35000);
    }

    @Test
    void noSeAgendaEnElPasado() {
        rechaza(peticion(HOY.atTime(14, 59)), ReglaNegocioException.class);
    }

    @Test
    void noSeAgendaSiTerminaDespuesDelCierre() {
        rechaza(peticion(HOY.atTime(18, 45)), ReglaNegocioException.class);
    }

    @Test
    void noSeAgendaConUnEstilistaQueNoOfreceElServicio() {
        mateo.setServicios(List.of());

        rechaza(peticion(HOY.atTime(17, 0)), ReglaNegocioException.class);
    }

    @Test
    void unServicioOEstilistaInactivoNoSeEncuentra() {
        corte.setActivo(false);
        rechaza(peticion(HOY.atTime(17, 0)), NoEncontradoException.class);

        corte.setActivo(true);
        mateo.setActivo(false);
        rechaza(peticion(HOY.atTime(17, 0)), NoEncontradoException.class);
    }

    @Test
    void siHayCruceNoSeAgendaNiSeCreaElCliente() {
        when(citaRepository.existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(eq(1L),
                eq(3L), any(), any(), any())).thenReturn(true);

        rechaza(peticion(HOY.atTime(17, 0)), ReglaNegocioException.class);
    }

    @Test
    void sinFechaSeListanLasCitasDeHoyEnColombia() {
        citaServicio.listar(new UsuarioPrincipal(camilo), null);

        verify(citaRepository).findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAscIdAsc(1L,
                HOY.atStartOfDay(), HOY.plusDays(1).atStartOfDay());
    }

    @Test
    void elDuenoConfirmaUnaReservaYCambiaLaFechaDeActualizacion() {
        existe(cita(mateo, EstadoCita.PENDIENTE));
        when(citaRepository.saveAndFlush(any())).then(AdditionalAnswers.returnsFirstArg());

        CitaRespuesta cita = citaServicio.cambiarEstado(new UsuarioPrincipal(camilo), 25L, EstadoCita.CONFIRMADA);

        assertThat(cita.estado()).isEqualTo(EstadoCita.CONFIRMADA);
        assertThat(cita.fechaActualizacion()).isEqualTo(AHORA).isAfter(cita.fechaCreacion());
    }

    @Test
    void unCambioQueNoEstaEnElSpecSeRechaza() {
        existe(cita(mateo, EstadoCita.CONFIRMADA));

        noCambia(camilo, EstadoCita.PENDIENTE, ReglaNegocioException.class);
    }

    @Test
    void unEstilistaNoEncuentraLaCitaDeOtro() {
        existe(cita(sara, EstadoCita.CONFIRMADA));

        noCambia(mateo, EstadoCita.COMPLETADA, NoEncontradoException.class);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCita.class, names = {"PENDIENTE", "CONFIRMADA", "CANCELADA"})
    void unEstilistaSoloPuedeCompletarOMarcarNoAsistio(EstadoCita destino) {
        existe(cita(mateo, EstadoCita.CONFIRMADA));

        noCambia(mateo, destino, AccionNoPermitidaException.class);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCita.class, names = {"COMPLETADA", "NO_ASISTIO"})
    void unEstilistaCierraSuPropiaCita(EstadoCita destino) {
        existe(cita(mateo, EstadoCita.CONFIRMADA));
        when(citaRepository.saveAndFlush(any())).then(AdditionalAnswers.returnsFirstArg());

        assertThat(citaServicio.cambiarEstado(new UsuarioPrincipal(mateo), 25L, destino).estado())
                .isEqualTo(destino);
    }

    private void rechaza(CitaPeticion peticion, Class<? extends Exception> error) {
        assertThatThrownBy(() -> citaServicio.agendarDesdeSalon(1L, peticion)).isInstanceOf(error);
        verify(citaRepository, never()).save(any());
        verifyNoInteractions(clienteServicio);
    }

    private void noCambia(Usuario usuario, EstadoCita destino, Class<? extends Exception> error) {
        UsuarioPrincipal sesion = new UsuarioPrincipal(usuario);
        assertThatThrownBy(() -> citaServicio.cambiarEstado(sesion, 25L, destino)).isInstanceOf(error);
        verify(citaRepository, never()).saveAndFlush(any());
    }

    private void existe(Cita cita) {
        when(citaRepository.findByIdAndSalonId(25L, 1L)).thenReturn(Optional.of(cita));
    }

    private Cita cita(Usuario estilista, EstadoCita estado) {
        LocalDateTime inicio = HOY.atTime(17, 0);
        return new Cita(salon, valentina, estilista, corte, new Intervalo(inicio, inicio.plusMinutes(45)), estado,
                OrigenCita.SALON, null, AHORA.minusDays(1));
    }

    private static CitaPeticion peticion(LocalDateTime inicio) {
        return new CitaPeticion("Valentina Ruiz", "300 111 2233", 7L, 3L, inicio, null);
    }

    private static <T> T conId(T entidad, Long id) {
        ReflectionTestUtils.setField(entidad, "id", id);
        return entidad;
    }
}
