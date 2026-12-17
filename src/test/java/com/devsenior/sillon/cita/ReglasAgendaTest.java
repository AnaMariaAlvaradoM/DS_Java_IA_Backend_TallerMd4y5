package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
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

    private static final LocalDate LUNES = LocalDate.of(2026, 12, 14);
    private static final LocalDate MIERCOLES = LocalDate.of(2026, 12, 16);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 12, 20);

    private final ReglasAgenda reglas = new ReglasAgenda();
    private final ConfiguracionSalon config = ConfiguracionSalon.porDefecto(); // 8:00 a 19:00, sin domingos, 30 min

    private Cita ocupada(LocalDateTime inicio, LocalDateTime fin) {
        Cita c = new Cita();
        c.setInicio(inicio);
        c.setFin(fin);
        return c;
    }

    @Test
    void citaDentroDelHorarioEsValida() {
        assertDoesNotThrow(() -> reglas.validarHorario(config, MIERCOLES.atTime(10, 30), MIERCOLES.atTime(11, 15)));
    }

    @Test
    void citaQueTerminaDespuesDelCierreSeRechazaYElMensajeDiceElHorario() {
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(config, MIERCOLES.atTime(18, 45), MIERCOLES.atTime(19, 30)));
        assertTrue(e.getMessage().contains("08:00"));
        assertTrue(e.getMessage().contains("19:00"));
    }

    @Test
    void citaQueEmpiezaAntesDeAbrirSeRechaza() {
        assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(config, MIERCOLES.atTime(7, 30), MIERCOLES.atTime(8, 15)));
    }

    @Test
    void domingoCerradoSeRechaza() {
        assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(config, DOMINGO.atTime(10, 0), DOMINGO.atTime(10, 45)));
    }

    @Test
    void domingoAbiertoSeAcepta() {
        ConfiguracionSalon abre = ConfiguracionSalon.porDefecto();
        abre.setAbreDomingos(true);
        assertDoesNotThrow(() -> reglas.validarHorario(abre, DOMINGO.atTime(10, 0), DOMINGO.atTime(10, 45)));
    }

    @Test
    void horariosLibresExcluyenLosCrucesConCitasOcupadas() {
        List<Cita> ocupadas = List.of(ocupada(MIERCOLES.atTime(10, 0), MIERCOLES.atTime(10, 45)));
        List<LocalTime> libres = reglas.horariosLibres(config, MIERCOLES, 45, ocupadas, LUNES.atTime(10, 0));

        assertFalse(libres.contains(LocalTime.of(9, 30)), "9:30 terminaría a las 10:15, encima de la cita");
        assertFalse(libres.contains(LocalTime.of(10, 0)));
        assertFalse(libres.contains(LocalTime.of(10, 30)));
        assertTrue(libres.contains(LocalTime.of(9, 0)));
        assertTrue(libres.contains(LocalTime.of(11, 0)));
    }

    @Test
    void unDiaCerradoNoTieneHorariosLibres() {
        assertTrue(reglas.horariosLibres(config, DOMINGO, 45, List.of(), LUNES.atTime(10, 0)).isEmpty());
    }

    @Test
    void hoyNoOfreceHorasQueYaPasaron() {
        List<LocalTime> libres = reglas.horariosLibres(config, LUNES, 45, List.of(), LUNES.atTime(12, 10));
        assertEquals(LocalTime.of(12, 30), libres.get(0));
        assertTrue(libres.stream().noneMatch(h -> h.isBefore(LocalTime.of(12, 30))));
    }

    @Test
    void elUltimoHorarioDejaQueElServicioQuepaAntesDelCierre() {
        List<LocalTime> libres = reglas.horariosLibres(config, MIERCOLES, 45, List.of(), LUNES.atTime(10, 0));
        assertEquals(LocalTime.of(18, 0), libres.get(libres.size() - 1));
    }

    @Test
    void dosCitasSeCruzanSoloSiSeSolapan() {
        assertFalse(reglas.seCruzan(MIERCOLES.atTime(10, 0), MIERCOLES.atTime(10, 45),
                MIERCOLES.atTime(10, 45), MIERCOLES.atTime(11, 30)), "terminar a las 10:45 y empezar a las 10:45 no cruza");
        assertTrue(reglas.seCruzan(MIERCOLES.atTime(10, 0), MIERCOLES.atTime(10, 45),
                MIERCOLES.atTime(10, 30), MIERCOLES.atTime(11, 15)));
    }
}
