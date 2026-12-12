package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.devsenior.sillon.salon.ConfiguracionSalon;

class ReglasAgendaTest {

    private final ReglasAgenda reglas = new ReglasAgenda();
    private final LocalDate fecha = LocalDate.of(2026, 12, 15);
    private final ConfiguracionSalon configuracion =
            new ConfiguracionSalon(LocalTime.of(8, 0), LocalTime.of(19, 0), false, 30);

    @Test
    void generaHorariosDesdeLaAperturaEnIntervalosYRespetaElCierre() {
        List<LocalTime> horarios = reglas.horariosLibres(configuracion, fecha, 45, List.of(),
                fecha.atTime(7, 0));

        assertEquals(LocalTime.of(8, 0), horarios.get(0));
        assertTrue(horarios.contains(LocalTime.of(18, 0)));
        assertFalse(horarios.contains(LocalTime.of(18, 30)));
        assertEquals(21, horarios.size());
    }

    @Test
    void disponibilidadExcluyeLosHorariosQueSeCruzanConUnaCita() {
        Cita ocupada = cita(fecha.atTime(10, 0), fecha.atTime(10, 45));

        List<LocalTime> horarios = reglas.horariosLibres(configuracion, fecha, 45, List.of(ocupada),
                fecha.atTime(7, 0));

        assertFalse(horarios.contains(LocalTime.of(9, 30)));
        assertFalse(horarios.contains(LocalTime.of(10, 0)));
        assertFalse(horarios.contains(LocalTime.of(10, 30)));
        assertTrue(horarios.contains(LocalTime.of(11, 0)));
    }

    @Test
    void disponibilidadNoIncluyeIniciosEnElPasado() {
        List<LocalTime> horarios = reglas.horariosLibres(configuracion, fecha, 30, List.of(),
                fecha.atTime(10, 15));

        assertFalse(horarios.contains(LocalTime.of(10, 0)));
        assertTrue(horarios.contains(LocalTime.of(10, 30)));
    }

    @Test
    void disponibilidadNoOfreceHorariosLosDomingosCerrados() {
        LocalDate domingo = LocalDate.of(2026, 12, 13);

        assertTrue(reglas.horariosLibres(configuracion, domingo, 30, List.of(),
                domingo.atStartOfDay()).isEmpty());
    }

    @Test
    void disponibilidadPermiteQueElServicioTermineExactamenteAlCierre() {
        List<LocalTime> horarios = reglas.horariosLibres(configuracion, fecha, 60, List.of(),
                fecha.atTime(7, 0));

        assertTrue(horarios.contains(LocalTime.of(18, 0)));
        assertFalse(horarios.contains(LocalTime.of(18, 30)));
    }

    @Test
    void citasContiguasNoSeConsideranCruce() {
        assertFalse(reglas.seCruzan(fecha.atTime(9, 0), fecha.atTime(9, 45),
                fecha.atTime(9, 45), fecha.atTime(10, 30)));
        assertTrue(reglas.seCruzan(fecha.atTime(9, 0), fecha.atTime(10, 0),
                fecha.atTime(9, 45), fecha.atTime(10, 30)));
    }

    private Cita cita(LocalDateTime inicio, LocalDateTime fin) {
        Cita cita = new Cita();
        cita.setInicio(inicio);
        cita.setFin(fin);
        return cita;
    }
}
