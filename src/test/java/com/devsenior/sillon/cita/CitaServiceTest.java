package com.devsenior.sillon.cita;

import static com.devsenior.sillon.DatosDePrueba.CORTE_ID;
import static com.devsenior.sillon.DatosDePrueba.BARBA_ID;
import static com.devsenior.sillon.DatosDePrueba.MATEO_ID;
import static com.devsenior.sillon.DatosDePrueba.RELOJ;
import static com.devsenior.sillon.DatosDePrueba.SALON_ID;
import static com.devsenior.sillon.DatosDePrueba.SARA_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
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

import com.devsenior.sillon.DatosDePrueba;
import com.devsenior.sillon.cita.dto.CitaDTO;
import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cliente.ClienteService;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    private static final LocalDateTime MARTES_10_30 = LocalDateTime.of(2026, 10, 20, 10, 30);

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
    private Servicio corte;
    private Servicio barba;
    private Usuario mateo;
    private Usuario sara;

    @BeforeEach
    void setUp() {
        citaService = new CitaService(citaRepository, salonRepository, servicioRepository, usuarioRepository,
                clienteService, new ReglasAgenda(), new CitaMapper(), RELOJ);
        salon = DatosDePrueba.salon(Plan.GRATIS, 10);
        corte = DatosDePrueba.corte(salon);
        barba = DatosDePrueba.barba(salon);
        mateo = DatosDePrueba.estilista(MATEO_ID, "Mateo Gil", salon, corte, barba);
        sara = DatosDePrueba.estilista(SARA_ID, "Sara Mejía", salon, corte);
    }

    @Test
    void agendarDesdeSalon_citaValida_quedaConfirmadaConElPrecioDelServicio() {
        prepararAgendar(corte, sara);
        when(citaRepository.existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                eq(SARA_ID), anyCollection(), any(), any())).thenReturn(false);
        when(clienteService.buscarOCrear(any(), anyString(), anyString())).thenReturn(DatosDePrueba.cliente(salon));
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        CitaDTO cita = citaService.agendarDesdeSalon(SALON_ID, request(CORTE_ID, SARA_ID, MARTES_10_30));

        assertEquals(EstadoCita.CONFIRMADA, cita.estado());
        assertEquals(OrigenCita.SALON, cita.origen());
        assertEquals(35000, cita.precio());
        assertEquals(LocalDateTime.of(2026, 10, 20, 11, 15), cita.fin());
    }

    @Test
    void agendarDesdeSalon_enElPasado_noGuarda() {
        prepararAgendar(corte, sara);

        assertThrows(ReglaNegocioException.class, () -> citaService.agendarDesdeSalon(SALON_ID,
                request(CORTE_ID, SARA_ID, LocalDateTime.of(2025, 1, 15, 10, 0))));
        verify(citaRepository, never()).save(any());
        verify(clienteService, never()).buscarOCrear(any(), anyString(), anyString());
    }

    @Test
    void agendarDesdeSalon_conCruce_noGuarda() {
        prepararAgendar(corte, sara);
        when(citaRepository.existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                eq(SARA_ID), anyCollection(), any(), any())).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> citaService.agendarDesdeSalon(SALON_ID, request(CORTE_ID, SARA_ID, MARTES_10_30)));
        verify(citaRepository, never()).save(any());
        verify(clienteService, never()).buscarOCrear(any(), anyString(), anyString());
    }

    @Test
    void agendarDesdeSalon_estilistaQueNoOfreceElServicio_lanza409() {
        prepararAgendar(barba, sara);

        assertThrows(ReglaNegocioException.class,
                () -> citaService.agendarDesdeSalon(SALON_ID, request(BARBA_ID, SARA_ID, MARTES_10_30)));
        verify(citaRepository, never()).save(any());
    }

    @Test
    void reservarEnLinea_nacePendienteYEnLinea() {
        prepararAgendar(corte, mateo);
        when(citaRepository.existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                eq(MATEO_ID), anyCollection(), any(), any())).thenReturn(false);
        when(clienteService.buscarOCrear(any(), anyString(), anyString())).thenReturn(DatosDePrueba.cliente(salon));
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        CitaDTO cita = citaService.reservarEnLinea(SALON_ID, request(CORTE_ID, MATEO_ID, MARTES_10_30));

        assertEquals(EstadoCita.PENDIENTE, cita.estado());
        assertEquals(OrigenCita.EN_LINEA, cita.origen());
    }

    @Test
    void cambiarEstado_estilistaTocaCitaAjena_lanza404() {
        Cita citaDeSara = DatosDePrueba.cita(40L, salon, sara, corte, MARTES_10_30, EstadoCita.CONFIRMADA);
        when(citaRepository.findByIdAndSalonId(40L, SALON_ID)).thenReturn(Optional.of(citaDeSara));

        assertThrows(RecursoNoEncontradoException.class, () -> citaService.cambiarEstado(
                DatosDePrueba.principalEstilista(MATEO_ID), 40L, EstadoCita.COMPLETADA));
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void cambiarEstado_estilistaIntentaCancelar_lanza403() {
        Cita citaDeMateo = DatosDePrueba.cita(41L, salon, mateo, corte, MARTES_10_30, EstadoCita.CONFIRMADA);
        when(citaRepository.findByIdAndSalonId(41L, SALON_ID)).thenReturn(Optional.of(citaDeMateo));

        assertThrows(AccionNoPermitidaException.class, () -> citaService.cambiarEstado(
                DatosDePrueba.principalEstilista(MATEO_ID), 41L, EstadoCita.CANCELADA));
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void cambiarEstado_estilistaMarcaSuCitaCompletada_actualizaLaFecha() {
        Cita citaDeMateo = DatosDePrueba.cita(41L, salon, mateo, corte, MARTES_10_30, EstadoCita.CONFIRMADA);
        when(citaRepository.findByIdAndSalonId(41L, SALON_ID)).thenReturn(Optional.of(citaDeMateo));
        when(citaRepository.saveAndFlush(citaDeMateo)).thenReturn(citaDeMateo);

        CitaDTO cita = citaService.cambiarEstado(DatosDePrueba.principalEstilista(MATEO_ID), 41L, EstadoCita.COMPLETADA);

        assertEquals(EstadoCita.COMPLETADA, cita.estado());
        assertEquals(DatosDePrueba.AHORA, cita.fechaActualizacion());
    }

    @Test
    void cambiarEstado_transicionNoPermitida_noGuarda() {
        Cita confirmada = DatosDePrueba.cita(42L, salon, mateo, corte, MARTES_10_30, EstadoCita.CONFIRMADA);
        when(citaRepository.findByIdAndSalonId(42L, SALON_ID)).thenReturn(Optional.of(confirmada));

        assertThrows(ReglaNegocioException.class,
                () -> citaService.cambiarEstado(DatosDePrueba.dueno(), 42L, EstadoCita.PENDIENTE));
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void datosRecordatorio_citaCompletada_lanza409() {
        Cita completada = DatosDePrueba.cita(43L, salon, sara, corte, MARTES_10_30, EstadoCita.COMPLETADA);
        when(citaRepository.findByIdAndSalonId(43L, SALON_ID)).thenReturn(Optional.of(completada));

        assertThrows(ReglaNegocioException.class, () -> citaService.datosRecordatorio(SALON_ID, 43L));
    }

    @Test
    void datosRecordatorio_escribeLosSeisDatosEnEspanolDeColombia() {
        Cita cita = DatosDePrueba.cita(44L, salon, sara, corte, MARTES_10_30, EstadoCita.CONFIRMADA);
        when(citaRepository.findByIdAndSalonId(44L, SALON_ID)).thenReturn(Optional.of(cita));

        String datos = citaService.datosRecordatorio(SALON_ID, 44L).datos();

        assertEquals(String.join("\n",
                "Servicio: Corte clásico (45 minutos)",
                "Estilista: Sara Mejía",
                "Fecha: martes 20 de octubre",
                "Hora: 10:30 a. m.",
                "Valor: $35.000",
                "Dirección: Calle 10 # 43-20, Medellín"), datos);
    }

    private void prepararAgendar(Servicio servicio, Usuario estilista) {
        when(salonRepository.findById(SALON_ID)).thenReturn(Optional.of(salon));
        when(servicioRepository.findByIdAndSalonId(servicio.getId(), SALON_ID)).thenReturn(Optional.of(servicio));
        when(usuarioRepository.findByIdAndSalonIdAndRol(estilista.getId(), SALON_ID, Rol.ESTILISTA))
                .thenReturn(Optional.of(estilista));
    }

    private CitaRequest request(Long servicioId, Long estilistaId, LocalDateTime inicio) {
        return new CitaRequest("Andrés Gómez", "310 222 3344", servicioId, estilistaId, inicio, null);
    }
}
