package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;

class ReglasAgendaTest {

    private static final LocalDate MARTES = LocalDate.of(2026, 10, 20);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 10, 25);
    private static final LocalDateTime LUNES_ANTERIOR = LocalDateTime.of(2026, 10, 19, 9, 0);

    private final ReglasAgenda reglas = new ReglasAgenda();
    private final ConfiguracionSalon horario = ConfiguracionSalon.porDefecto();

    @Test
    void validarHorario_citaDentroDelHorario_noLanzaError() {
        assertDoesNotThrow(() -> reglas.validarHorario(horario, MARTES.atTime(10, 30), MARTES.atTime(11, 15)));
    }

    @Test
    void validarHorario_terminaDespuesDelCierre_lanza409() {
        assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(horario, MARTES.atTime(18, 45), MARTES.atTime(19, 30)));
    }

    @Test
    void validarHorario_empiezaAntesDeAbrir_lanza409() {
        assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(horario, MARTES.atTime(7, 30), MARTES.atTime(8, 15)));
    }

    @Test
    void validarHorario_domingoConSalonCerrado_lanza409() {
        assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(horario, DOMINGO.atTime(10, 0), DOMINGO.atTime(10, 45)));
    }

    @Test
    void horariosLibres_excluyeLasHorasQueSeCruzan() {
        List<ReglasAgenda.Intervalo> ocupados = List.of(
                new ReglasAgenda.Intervalo(MARTES.atTime(10, 0), MARTES.atTime(10, 45)));

        List<LocalTime> libres = reglas.horariosLibres(horario, MARTES, 45, ocupados, LUNES_ANTERIOR);

        assertFalse(libres.contains(LocalTime.of(9, 30)));
        assertFalse(libres.contains(LocalTime.of(10, 0)));
        assertFalse(libres.contains(LocalTime.of(10, 30)));
        assertTrue(libres.contains(LocalTime.of(9, 0)));
        assertTrue(libres.contains(LocalTime.of(11, 0)));
    }

    @Test
    void horariosLibres_elServicioDebeCaberAntesDelCierre() {
        List<LocalTime> libres = reglas.horariosLibres(horario, MARTES, 45, List.of(), LUNES_ANTERIOR);

        assertTrue(libres.contains(LocalTime.of(8, 0)));
        assertTrue(libres.contains(LocalTime.of(18, 0)));
        assertFalse(libres.contains(LocalTime.of(18, 30)));
    }

    @Test
    void horariosLibres_unDiaCerradoNoTieneHorarios() {
        assertTrue(reglas.horariosLibres(horario, DOMINGO, 45, List.of(), LUNES_ANTERIOR).isEmpty());
    }

    @Test
    void horariosLibres_hoyNoOfreceHorasPasadas() {
        LocalDateTime hoyALasDiez = MARTES.atTime(10, 0);

        List<LocalTime> libres = reglas.horariosLibres(horario, MARTES, 30, List.of(), hoyALasDiez);

        assertFalse(libres.contains(LocalTime.of(9, 30)));
        assertTrue(libres.contains(LocalTime.of(10, 0)));
    }

    @Test
    void seCruzan_unaCitaQueTerminaCuandoEmpiezaLaOtraNoSeCruza() {
        assertFalse(ReglasAgenda.seCruzan(MARTES.atTime(10, 0), MARTES.atTime(10, 45),
                MARTES.atTime(10, 45), MARTES.atTime(11, 30)));
        assertTrue(ReglasAgenda.seCruzan(MARTES.atTime(10, 0), MARTES.atTime(10, 45),
                MARTES.atTime(10, 30), MARTES.atTime(11, 0)));
    }
}
