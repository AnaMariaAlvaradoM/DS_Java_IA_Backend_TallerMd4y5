package com.devsenior.sillon.cita;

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

    private static final LocalDate FECHA = LocalDate.of(2026, 11, 25);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 11, 22);

    private final ReglasAgenda reglas = new ReglasAgenda();
    private final ConfiguracionSalon configuracion =
            new ConfiguracionSalon(LocalTime.of(8, 0), LocalTime.of(19, 0), false, 30);

    @Test
    void domingoCerradoRechazaLaCita() {
        LocalDateTime inicio = DOMINGO.atTime(10, 0);
        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(configuracion, inicio, inicio.plusMinutes(30)));
        assertTrue(excepcion.getMessage().contains("domingos"));
    }

    @Test
    void domingoAbiertoAceptaLaCita() {
        ConfiguracionSalon conDomingos =
                new ConfiguracionSalon(LocalTime.of(8, 0), LocalTime.of(19, 0), true, 30);
        LocalDateTime inicio = DOMINGO.atTime(10, 0);
        reglas.validarHorario(conDomingos, inicio, inicio.plusMinutes(30));
    }

    @Test
    void citaAntesDeLaAperturaSeRechaza() {
        LocalDateTime inicio = FECHA.atTime(7, 0);
        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(configuracion, inicio, inicio.plusMinutes(30)));
        assertTrue(excepcion.getMessage().contains("horario"));
    }

    @Test
    void citaDespuesDelCierreSeRechaza() {
        LocalDateTime inicio = FECHA.atTime(18, 45);
        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(configuracion, inicio, inicio.plusMinutes(30)));
        assertTrue(excepcion.getMessage().contains("horario"));
    }

    @Test
    void citaQueCruzaMedianocheSeRechaza() {
        LocalDateTime inicio = FECHA.atTime(18, 0);
        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(configuracion, inicio, inicio.plusDays(1)));
        assertTrue(excepcion.getMessage().contains("horario"));
    }

    @Test
    void citaDentroDelHorarioSeAcepta() {
        LocalDateTime inicio = FECHA.atTime(9, 0);
        reglas.validarHorario(configuracion, inicio, inicio.plusMinutes(30));
    }

    @Test
    void horariosSolapadosSeCruzan() {
        assertTrue(reglas.seCruzan(FECHA.atTime(9, 0), FECHA.atTime(10, 0),
                FECHA.atTime(9, 30), FECHA.atTime(10, 30)));
    }

    @Test
    void horariosIdenticosSeCruzan() {
        assertTrue(reglas.seCruzan(FECHA.atTime(9, 0), FECHA.atTime(9, 30),
                FECHA.atTime(9, 0), FECHA.atTime(9, 30)));
    }

    @Test
    void horariosQueSeTocanNoSeCruzan() {
        assertFalse(reglas.seCruzan(FECHA.atTime(9, 0), FECHA.atTime(10, 0),
                FECHA.atTime(10, 0), FECHA.atTime(11, 0)));
    }

    @Test
    void domingoCerradoNoTieneHorariosLibres() {
        List<LocalDateTime> libres = reglas.calcularHorariosLibres(configuracion, DOMINGO, 30,
                List.of(), DOMINGO.atTime(7, 0));
        assertTrue(libres.isEmpty());
    }

    @Test
    void horariosPasadosNoEstanLibres() {
        List<LocalDateTime> libres = reglas.calcularHorariosLibres(configuracion, FECHA, 30,
                List.of(), FECHA.atTime(10, 0));
        assertFalse(libres.contains(FECHA.atTime(8, 0)));
        assertFalse(libres.contains(FECHA.atTime(10, 0)));
        assertTrue(libres.contains(FECHA.atTime(10, 30)));
        assertEquals(FECHA.atTime(10, 30), libres.get(0));
    }

    @Test
    void horariosOcupadosNoEstanLibres() {
        Cita ocupada = new Cita();
        ocupada.setInicio(FECHA.atTime(11, 0));
        ocupada.setFin(FECHA.atTime(11, 30));
        List<LocalDateTime> libres = reglas.calcularHorariosLibres(configuracion, FECHA, 30,
                List.of(ocupada), FECHA.atTime(7, 0));
        assertFalse(libres.contains(FECHA.atTime(11, 0)));
        assertTrue(libres.contains(FECHA.atTime(11, 30)));
        assertTrue(libres.contains(FECHA.atTime(12, 0)));
    }
}
