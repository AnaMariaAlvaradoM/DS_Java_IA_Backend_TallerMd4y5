package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.devsenior.sillon.apoyo.DatosPrueba;
import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.GestionClientes;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepositorio;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepositorio;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GestionCitasTest {

    private static final LocalDateTime MIERCOLES_1030 = LocalDateTime.of(2026, 12, 16, 10, 30);

    @Mock
    private CitaRepositorio citas;
    @Mock
    private SalonRepositorio salones;
    @Mock
    private ServicioRepositorio servicios;
    @Mock
    private UsuarioRepositorio usuarios;
    @Mock
    private GestionClientes clientes;

    private GestionCitas gestion;
    private Salon salon;
    private Servicio corte;
    private Usuario sara;
    private Cliente cliente;

    @BeforeEach
    void preparar() {
        salon = DatosPrueba.salon(1L);
        corte = DatosPrueba.servicio(10L, salon, "Corte clásico", 45, 35000);
        Servicio barba = DatosPrueba.servicio(11L, salon, "Arreglo de barba", 30, 20000);
        sara = DatosPrueba.estilista(20L, salon, corte);
        cliente = DatosPrueba.cliente(30L, salon);
        gestion = new GestionCitas(citas, salones, servicios, usuarios, clientes, new ReglasAgenda(),
                DatosPrueba.reloj());

        when(salones.findById(1L)).thenReturn(Optional.of(salon));
        when(servicios.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(corte));
        when(servicios.findByIdAndSalonId(11L, 1L)).thenReturn(Optional.of(barba));
        when(usuarios.findByIdAndSalonIdAndRol(20L, 1L, Rol.ESTILISTA)).thenReturn(Optional.of(sara));
        when(clientes.buscarOCrear(eq(1L), anyString(), anyString())).thenReturn(cliente);
        when(citas.existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(eq(20L), any(), any(), any()))
                .thenReturn(false);
        when(citas.saveAndFlush(any(Cita.class))).thenAnswer(i -> i.getArgument(0));
    }

    private CitaSolicitud solicitud(Long servicioId, LocalDateTime inicio) {
        return new CitaSolicitud("Andrés Gómez", "310 222 3344", servicioId, 20L, inicio, null);
    }

    private UsuarioPrincipal dueno() {
        return new UsuarioPrincipal(1L, 1L, "camilo@navaja.co", "x", Rol.DUENO, true);
    }

    private UsuarioPrincipal estilista(long id) {
        return new UsuarioPrincipal(id, 1L, "sara@navaja.co", "x", Rol.ESTILISTA, true);
    }

    private Cita citaEnBd(Usuario estilista, EstadoCita estado) {
        Cita c = DatosPrueba.cita(salon, corte, estilista, cliente, estado, MIERCOLES_1030);
        when(citas.findByIdAndSalonId(100L, 1L)).thenReturn(Optional.of(c));
        return c;
    }

    // ---- agendar ----

    @Test
    void citaDelSalonQuedaConfirmadaConElPrecioDelServicio() {
        CitaRespuesta r = gestion.crearDelSalon(1L, solicitud(10L, MIERCOLES_1030));

        assertEquals(EstadoCita.CONFIRMADA, r.estado());
        assertEquals(OrigenCita.SALON, r.origen());
        assertEquals(35000, r.precio());
        assertEquals(LocalDateTime.of(2026, 12, 16, 11, 15), r.fin());
    }

    @Test
    void reservaEnLineaQuedaPendiente() {
        CitaRespuesta r = gestion.reservarEnLinea(1L, solicitud(10L, MIERCOLES_1030));

        assertEquals(EstadoCita.PENDIENTE, r.estado());
        assertEquals(OrigenCita.EN_LINEA, r.origen());
    }

    @Test
    void citaEnElPasadoNoSeGuarda() {
        assertThrows(ReglaNegocioException.class,
                () -> gestion.crearDelSalon(1L, solicitud(10L, LocalDateTime.of(2026, 12, 14, 9, 0))));
        verify(citas, never()).saveAndFlush(any());
    }

    @Test
    void citaConCruceNoSeGuarda() {
        when(citas.existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(eq(20L), any(), any(), any()))
                .thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> gestion.crearDelSalon(1L, solicitud(10L, MIERCOLES_1030)));
        verify(citas, never()).saveAndFlush(any());
    }

    @Test
    void citaFueraDeHorarioNoSeGuarda() {
        assertThrows(ReglaNegocioException.class,
                () -> gestion.crearDelSalon(1L, solicitud(10L, LocalDateTime.of(2026, 12, 16, 18, 45))));
        verify(citas, never()).saveAndFlush(any());
    }

    @Test
    void citaUnDomingoNoSeGuarda() {
        assertThrows(ReglaNegocioException.class,
                () -> gestion.crearDelSalon(1L, solicitud(10L, LocalDateTime.of(2026, 12, 20, 10, 0))));
        verify(citas, never()).saveAndFlush(any());
    }

    @Test
    void estilistaQueNoOfreceElServicioSeRechaza() {
        assertThrows(ReglaNegocioException.class, () -> gestion.crearDelSalon(1L, solicitud(11L, MIERCOLES_1030)));
        verify(citas, never()).saveAndFlush(any());
    }

    @Test
    void servicioQueNoEsDelSalonDa404() {
        assertThrows(RecursoNoEncontradoException.class, () -> gestion.crearDelSalon(1L, solicitud(99L, MIERCOLES_1030)));
    }

    // ---- cambiar estado ----

    @Test
    void estilistaNoPuedeTocarLaCitaDeOtroEstilista() {
        Usuario otro = DatosPrueba.estilista(21L, salon, corte);
        citaEnBd(otro, EstadoCita.CONFIRMADA);

        assertThrows(RecursoNoEncontradoException.class,
                () -> gestion.cambiarEstado(estilista(20L), 100L, EstadoCita.COMPLETADA));
    }

    @Test
    void estilistaNoPuedeCancelarSuCita() {
        citaEnBd(sara, EstadoCita.CONFIRMADA);

        assertThrows(AccionNoPermitidaException.class,
                () -> gestion.cambiarEstado(estilista(20L), 100L, EstadoCita.CANCELADA));
        verify(citas, never()).saveAndFlush(any());
    }

    @Test
    void estilistaMarcaSuCitaComoCompletada() {
        citaEnBd(sara, EstadoCita.CONFIRMADA);

        CitaRespuesta r = gestion.cambiarEstado(estilista(20L), 100L, EstadoCita.COMPLETADA);

        assertEquals(EstadoCita.COMPLETADA, r.estado());
    }

    @Test
    void transicionNoPermitidaNoSeGuarda() {
        citaEnBd(sara, EstadoCita.CONFIRMADA);

        assertThrows(ReglaNegocioException.class, () -> gestion.cambiarEstado(dueno(), 100L, EstadoCita.PENDIENTE));
        verify(citas, never()).saveAndFlush(any());
    }

    @Test
    void duenoConfirmaUnaReservaPendiente() {
        citaEnBd(sara, EstadoCita.PENDIENTE);

        CitaRespuesta r = gestion.cambiarEstado(dueno(), 100L, EstadoCita.CONFIRMADA);

        assertEquals(EstadoCita.CONFIRMADA, r.estado());
    }

    @Test
    void citaDeOtroSalonDa404() {
        UsuarioPrincipal duenoOtroSalon = new UsuarioPrincipal(2L, 2L, "diana@aurora.co", "x", Rol.DUENO, true);

        assertThrows(RecursoNoEncontradoException.class,
                () -> gestion.cambiarEstado(duenoOtroSalon, 100L, EstadoCita.CONFIRMADA));
    }
}