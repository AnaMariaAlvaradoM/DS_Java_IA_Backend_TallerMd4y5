package com.devsenior.sillon.cita.service;

import com.devsenior.sillon.cita.model.Cita;
import com.devsenior.sillon.cita.model.EstadoCita;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReglasAgendaTest {

    private ReglasAgenda reglasAgenda;
    private ConfiguracionSalon configuracion;

    @BeforeEach
    void setUp() {
        reglasAgenda = new ReglasAgenda();
        configuracion = ConfiguracionSalon.porDefecto(); // 08:00 - 19:00, no domingos, intervalo 30
    }

    @Test
    void validarHorarioAceptaCitaEnLimitesDeAperturaYCierre() {
        LocalDate jueves = LocalDate.of(2026, 12, 10);

        assertDoesNotThrow(() -> reglasAgenda.validarHorario(
                LocalDateTime.of(jueves, LocalTime.of(8, 0)),
                LocalDateTime.of(jueves, LocalTime.of(8, 30)),
                configuracion));

        assertDoesNotThrow(() -> reglasAgenda.validarHorario(
                LocalDateTime.of(jueves, LocalTime.of(18, 30)),
                LocalDateTime.of(jueves, LocalTime.of(19, 0)),
                configuracion));
    }

    @Test
    void validarHorarioRechazaDomingoCerradoConMensajeDeHorario() {
        LocalDate domingo = LocalDate.of(2026, 12, 13);

        ReglaDeNegocioException ex = assertThrows(ReglaDeNegocioException.class, () ->
                reglasAgenda.validarHorario(
                        LocalDateTime.of(domingo, LocalTime.of(10, 0)),
                        LocalDateTime.of(domingo, LocalTime.of(10, 30)),
                        configuracion));

        assertTrue(ex.getMessage().contains("08:00"));
        assertTrue(ex.getMessage().contains("19:00"));
    }

    @Test
    void validarHorarioAceptaDomingoSiSalonAbreDomingos() {
        configuracion.setAbreDomingo(true);
        LocalDate domingo = LocalDate.of(2026, 12, 13);

        assertDoesNotThrow(() -> reglasAgenda.validarHorario(
                LocalDateTime.of(domingo, LocalTime.of(10, 0)),
                LocalDateTime.of(domingo, LocalTime.of(10, 45)),
                configuracion));
    }

    @Test
    void validarHorarioRechazaAntesDeAperturaODespuesDeCierreOMedianoche() {
        LocalDate jueves = LocalDate.of(2026, 12, 10);

        ReglaDeNegocioException antes = assertThrows(ReglaDeNegocioException.class, () ->
                reglasAgenda.validarHorario(
                        LocalDateTime.of(jueves, LocalTime.of(7, 30)),
                        LocalDateTime.of(jueves, LocalTime.of(8, 30)),
                        configuracion));
        assertTrue(antes.getMessage().contains("08:00"));
        assertTrue(antes.getMessage().contains("19:00"));

        ReglaDeNegocioException despues = assertThrows(ReglaDeNegocioException.class, () ->
                reglasAgenda.validarHorario(
                        LocalDateTime.of(jueves, LocalTime.of(18, 30)),
                        LocalDateTime.of(jueves, LocalTime.of(19, 15)),
                        configuracion));
        assertTrue(despues.getMessage().contains("08:00"));
        assertTrue(despues.getMessage().contains("19:00"));

        ReglaDeNegocioException otroDia = assertThrows(ReglaDeNegocioException.class, () ->
                reglasAgenda.validarHorario(
                        LocalDateTime.of(jueves, LocalTime.of(18, 30)),
                        LocalDateTime.of(jueves.plusDays(1), LocalTime.of(8, 30)),
                        configuracion));
        assertTrue(otroDia.getMessage().contains("08:00"));
        assertTrue(otroDia.getMessage().contains("19:00"));
    }

    @Test
    void seCruzanDetectaSolapamientoYPermiteCitasContiguas() {
        LocalDate jueves = LocalDate.of(2026, 12, 10);

        // 10:00-10:45 y 10:45-11:15 son contiguas: NO se cruzan
        assertFalse(reglasAgenda.seCruzan(
                LocalDateTime.of(jueves, LocalTime.of(10, 0)),
                LocalDateTime.of(jueves, LocalTime.of(10, 45)),
                LocalDateTime.of(jueves, LocalTime.of(10, 45)),
                LocalDateTime.of(jueves, LocalTime.of(11, 15))));

        // 10:00-10:45 y 10:30-11:00 se solapan: SÍ se cruzan
        assertTrue(reglasAgenda.seCruzan(
                LocalDateTime.of(jueves, LocalTime.of(10, 0)),
                LocalDateTime.of(jueves, LocalTime.of(10, 45)),
                LocalDateTime.of(jueves, LocalTime.of(10, 30)),
                LocalDateTime.of(jueves, LocalTime.of(11, 0))));
    }

    @Test
    void calcularHorariosLibresRetornaVacioEnDomingoCerrado() {
        LocalDate domingo = LocalDate.of(2026, 12, 13);
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 10, 9, 0);

        List<LocalTime> libres = reglasAgenda.calcularHorariosLibres(
                domingo, 30, configuracion, List.of(), ahora);

        assertTrue(libres.isEmpty());
    }

    @Test
    void calcularHorariosLibresDescartaPasadosCrucesYNoQueNoCabenAntesDelCierre() {
        configuracion.setHoraApertura(LocalTime.of(8, 0));
        configuracion.setHoraCierre(LocalTime.of(12, 0));
        configuracion.setIntervaloMinutos(30);

        LocalDate jueves = LocalDate.of(2026, 12, 10);
        LocalDateTime ahora = LocalDateTime.of(jueves, LocalTime.of(9, 15));

        Cita confirmada = crearCita(jueves, LocalTime.of(10, 0), LocalTime.of(10, 45), EstadoCita.CONFIRMADA);
        Cita cancelada = crearCita(jueves, LocalTime.of(11, 0), LocalTime.of(11, 30), EstadoCita.CANCELADA);

        // Duración 45 min, cierre 12:00 -> último inicio posible es 11:15 (pero intervalos son cada 30 min: 11:00 cabe, 11:30 termina 12:15 y no cabe).
        // Pasados (< 09:15): 08:00, 08:30, 09:00 descartados.
        // 09:30 -> 09:30-10:15 se cruza con confirmada (10:00-10:45) -> descartado.
        // 10:00 -> se cruza -> descartado.
        // 10:30 -> 10:30-11:15 se cruza con confirmada (10:00-10:45) -> descartado.
        // 11:00 -> 11:00-11:45 libre (cancelada no ocupa agenda, y 11:45 <= 12:00).
        // 11:30 -> 11:30-12:15 pasa de las 12:00 -> descartado.
        List<LocalTime> libres = reglasAgenda.calcularHorariosLibres(
                jueves, 45, configuracion, List.of(confirmada, cancelada), ahora);

        assertEquals(List.of(LocalTime.of(11, 0)), libres);
    }

    private Cita crearCita(LocalDate fecha, LocalTime inicio, LocalTime fin, EstadoCita estado) {
        Cita cita = new Cita();
        cita.setInicio(LocalDateTime.of(fecha, inicio));
        cita.setFin(LocalDateTime.of(fecha, fin));
        cita.setEstado(estado);
        return cita;
    }
}
