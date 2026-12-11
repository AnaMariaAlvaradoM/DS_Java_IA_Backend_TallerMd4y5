package com.devsenior.sillon.cita;

import com.devsenior.sillon.compartido.excepciones.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReglasAgendaTest {

    private ReglasAgenda reglasAgenda;
    private ConfiguracionSalon configuracion;

    private static final LocalDate HOY =
            LocalDate.of(2026, 12, 7);

    private static final LocalDate MANANA =
            HOY.plusDays(1);

    private static final LocalDate DOMINGO =
            LocalDate.of(2026, 12, 13);

    @BeforeEach
    void configurar() {

        Clock clock = Clock.fixed(
                Instant.parse("2026-12-07T15:00:00Z"),
                ZoneId.of("America/Bogota")
        );

        reglasAgenda = new ReglasAgenda(clock);

        configuracion = new ConfiguracionSalon(
                LocalTime.of(8, 0),
                LocalTime.of(19, 0),
                false,
                30
        );
    }

    // AG01

    @Test
    void debePermitirCitaDentroDelHorario() {

        assertDoesNotThrow(() ->
                reglasAgenda.validarHorario(
                        configuracion,
                        MANANA.atTime(10, 0),
                        MANANA.atTime(10, 45)
                )
        );
    }

    // AG02

    @Test
    void debeRechazarCitaQueTerminaDespuesDelCierre() {

        assertThrows(
                ReglaNegocioException.class,
                () -> reglasAgenda.validarHorario(
                        configuracion,
                        MANANA.atTime(18, 30),
                        MANANA.atTime(19, 15)
                )
        );
    }

    // AG03

    @Test
    void debeRechazarCitaAntesDeLaApertura() {

        assertThrows(
                ReglaNegocioException.class,
                () -> reglasAgenda.validarHorario(
                        configuracion,
                        MANANA.atTime(7, 30),
                        MANANA.atTime(8, 15)
                )
        );
    }

    // AG04

    @Test
    void debeRechazarCitaEnDomingoCerrado() {

        assertThrows(
                ReglaNegocioException.class,
                () -> reglasAgenda.validarHorario(
                        configuracion,
                        DOMINGO.atTime(10, 0),
                        DOMINGO.atTime(10, 45)
                )
        );
    }

    // AG05

    @ParameterizedTest
    @EnumSource(
            value = EstadoCita.class,
            names = {"PENDIENTE", "CONFIRMADA"}
    )
    void debeExcluirHorariosConCruces(EstadoCita estado) {

        Cita cita = crearCita(
                MANANA.atTime(10, 0),
                MANANA.atTime(11, 0),
                estado
        );

        List<LocalTime> horarios =
                reglasAgenda.calcularHorariosLibres(
                        configuracion,
                        MANANA,
                        60,
                        List.of(cita)
                );

        assertFalse(horarios.contains(LocalTime.of(9, 30)));
        assertFalse(horarios.contains(LocalTime.of(10, 0)));
        assertFalse(horarios.contains(LocalTime.of(10, 30)));

        assertTrue(horarios.contains(LocalTime.of(9, 0)));
        assertTrue(horarios.contains(LocalTime.of(11, 0)));

        assertTrue(horarios.contains(LocalTime.of(18, 0)));
        assertFalse(horarios.contains(LocalTime.of(18, 30)));

        assertEquals(18, horarios.size());
    }

    // AG06

    @Test
    void noDebeOfrecerHorariosEnDomingoCerrado() {

        List<LocalTime> horarios =
                reglasAgenda.calcularHorariosLibres(
                        configuracion,
                        DOMINGO,
                        30,
                        List.of()
                );

        assertTrue(horarios.isEmpty());
    }

    // AG07

    @Test
    void noDebeOfrecerHorariosPasadosDeHoy() {

        List<LocalTime> horarios =
                reglasAgenda.calcularHorariosLibres(
                        configuracion,
                        HOY,
                        30,
                        List.of()
                );

        assertFalse(horarios.isEmpty());

        assertTrue(
                horarios.stream().noneMatch(
                        hora -> hora.isBefore(
                                LocalTime.of(10, 0)
                        )
                )
        );

        assertFalse(horarios.contains(LocalTime.of(9, 30)));
        assertTrue(horarios.contains(LocalTime.of(10, 0)));
        assertTrue(horarios.contains(LocalTime.of(10, 30)));

        assertEquals(18, horarios.size());
    }

    // AG08

    @Test
    void debePermitirCitaQueTerminaExactamenteAlCierre() {

        assertDoesNotThrow(() ->
                reglasAgenda.validarHorario(
                        configuracion,
                        MANANA.atTime(18, 15),
                        MANANA.atTime(19, 0)
                )
        );
    }

    // AG09

    @Test
    void debePermitirCitaEnDomingoHabilitado() {

        configuracion.setAbreDomingos(true);

        assertDoesNotThrow(() ->
                reglasAgenda.validarHorario(
                        configuracion,
                        DOMINGO.atTime(10, 0),
                        DOMINGO.atTime(10, 45)
                )
        );

        List<LocalTime> horarios =
                reglasAgenda.calcularHorariosLibres(
                        configuracion,
                        DOMINGO,
                        30,
                        List.of()
                );

        assertEquals(22, horarios.size());
    }

    // AG10

    @Test
    void debeRechazarCitaQueTerminaEnOtroDia() {

        assertThrows(
                ReglaNegocioException.class,
                () -> reglasAgenda.validarHorario(
                        configuracion,
                        MANANA.atTime(18, 30),
                        MANANA.plusDays(1).atTime(8, 30)
                )
        );
    }

    // AG11

    @Test
    void noDebeDetectarCruceEntreCitasConsecutivas() {

        boolean cruce = reglasAgenda.seCruzan(
                MANANA.atTime(10, 0),
                MANANA.atTime(11, 0),
                MANANA.atTime(11, 0),
                MANANA.atTime(12, 0)
        );

        assertFalse(cruce);
    }

    // AG12

    @ParameterizedTest
    @EnumSource(
            value = EstadoCita.class,
            names = {
                    "CANCELADA",
                    "COMPLETADA",
                    "NO_ASISTIO"
            }
    )
    void noDebeBloquearHorariosConEstadosFinales(
            EstadoCita estado) {

        Cita cita = crearCita(
                MANANA.atTime(10, 0),
                MANANA.atTime(11, 0),
                estado
        );

        List<LocalTime> horarios =
                reglasAgenda.calcularHorariosLibres(
                        configuracion,
                        MANANA,
                        30,
                        List.of(cita)
                );

        assertTrue(horarios.contains(LocalTime.of(10, 0)));
        assertTrue(horarios.contains(LocalTime.of(10, 30)));

        assertEquals(22, horarios.size());
    }

    // Metodo auxiliar

    private Cita crearCita(
            LocalDateTime inicio,
            LocalDateTime fin,
            EstadoCita estado) {

        Cita cita = new Cita();

        cita.setInicio(inicio);
        cita.setFin(fin);
        cita.setEstado(estado);

        return cita;
    }
}