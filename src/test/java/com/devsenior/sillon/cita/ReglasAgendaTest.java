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

    private static final LocalDate MARTES = LocalDate.of(2026, 10, 20);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 10, 18);

    private final ReglasAgenda reglas = new ReglasAgenda();
    private final ConfiguracionSalon configuracion = ConfiguracionSalon.porDefecto();

    @Test
    void aceptaCitaQueTerminaJustoAlCierre() {
        assertDoesNotThrow(() -> reglas.validarHorario(configuracion,
                MARTES.atTime(18, 15), MARTES.atTime(19, 0)));
    }

    @Test
    void rechazaCitaAntesDeLaApertura() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(configuracion,
                        MARTES.atTime(7, 30), MARTES.atTime(8, 15)));

        assertEquals(409, ex.getCodigo());
        assertTrue(ex.getMessage().contains("08:00 a 19:00"));
    }

    @Test
    void rechazaCitaQueTerminaDespuesDelCierre() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(configuracion,
                        MARTES.atTime(18, 45), MARTES.atTime(19, 30)));

        assertEquals(409, ex.getCodigo());
        assertTrue(ex.getMessage().contains("08:00 a 19:00"));
    }

    @Test
    void rechazaCitaQueCambiaDeDia() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(configuracion,
                        MARTES.atTime(23, 30), MARTES.plusDays(1).atTime(0, 30)));

        assertEquals(409, ex.getCodigo());
    }

    @Test
    void rechazaDomingoCuandoElSalonNoAbre() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> reglas.validarHorario(configuracion,
                        DOMINGO.atTime(10, 0), DOMINGO.atTime(10, 30)));

        assertEquals(409, ex.getCodigo());
        assertTrue(ex.getMessage().contains("domingos"));
    }

    @Test
    void calculaHorariosLibresDescartandoCruces() {
        Cita ocupada = cita(MARTES, LocalTime.of(10, 0), LocalTime.of(10, 45), EstadoCita.CONFIRMADA);

        List<LocalTime> libres = reglas.calcularHorariosLibres(configuracion, MARTES, 45,
                MARTES.atTime(7, 0), List.of(ocupada));

        assertEquals(List.of(LocalTime.of(8, 0), LocalTime.of(8, 30), LocalTime.of(9, 0),
                LocalTime.of(11, 0)), libres.subList(0, 4));
        assertFalse(libres.contains(LocalTime.of(9, 30)));
        assertFalse(libres.contains(LocalTime.of(10, 0)));
        assertFalse(libres.contains(LocalTime.of(10, 30)));
    }

    @Test
    void descartaHorasPasadas() {
        List<LocalTime> libres = reglas.calcularHorariosLibres(configuracion, MARTES, 30,
                MARTES.atTime(10, 15), List.of());

        assertFalse(libres.contains(LocalTime.of(10, 0)));
        assertTrue(libres.contains(LocalTime.of(10, 30)));
    }

    @Test
    void ignoraCitasCanceladasYCompletadas() {
        List<Cita> citas = List.of(
                cita(MARTES, LocalTime.of(10, 0), LocalTime.of(10, 30), EstadoCita.CANCELADA),
                cita(MARTES, LocalTime.of(11, 0), LocalTime.of(11, 30), EstadoCita.COMPLETADA));

        List<LocalTime> libres = reglas.calcularHorariosLibres(configuracion, MARTES, 30,
                MARTES.atTime(7, 0), citas);

        assertTrue(libres.contains(LocalTime.of(10, 0)));
        assertTrue(libres.contains(LocalTime.of(11, 0)));
    }

    @Test
    void domingoCerradoNoTieneHorariosLibres() {
        assertTrue(reglas.calcularHorariosLibres(configuracion, DOMINGO, 30,
                DOMINGO.atTime(7, 0), List.of()).isEmpty());
    }

    private Cita cita(LocalDate fecha, LocalTime inicio, LocalTime fin, EstadoCita estado) {
        return new Cita(null, null, null, null, fecha.atTime(inicio), fecha.atTime(fin), 0,
                estado, OrigenCita.SALON, null, fecha.atTime(7, 0), fecha.atTime(7, 0));
    }
}
