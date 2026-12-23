package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReglasAgendaTest {

    private ReglasAgenda reglasAgenda;
    private ConfiguracionSalon configPorDefecto;

    @BeforeEach
    void setUp() {
        reglasAgenda = new ReglasAgenda();
        configPorDefecto = ConfiguracionSalon.porDefecto(); // 08:00 a 19:00, domingos cerrado, intervalo 30 min
    }

    @Test
    void aceptaCitaDentroDelHorarioDelSalon() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 2, 10, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 12, 2, 10, 45);

        assertDoesNotThrow(() -> reglasAgenda.validarHorario(configPorDefecto, inicio, fin));
    }

    @Test
    void rechazaCitaQueTerminaDespuesDelCierre() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 2, 18, 30);
        LocalDateTime fin = LocalDateTime.of(2026, 12, 2, 19, 15);

        ConflictoException ex = assertThrows(
                ConflictoException.class,
                () -> reglasAgenda.validarHorario(configPorDefecto, inicio, fin)
        );
        assertTrue(ex.getMessage().contains("08:00"));
        assertTrue(ex.getMessage().contains("19:00"));
    }

    @Test
    void rechazaCitaQueEmpiezaAntesDeAbrir() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 2, 7, 30);
        LocalDateTime fin = LocalDateTime.of(2026, 12, 2, 8, 15);

        assertThrows(ConflictoException.class, () -> reglasAgenda.validarHorario(configPorDefecto, inicio, fin));
    }

    @Test
    void rechazaCitaEnDomingoCuandoElSalonEstaCerrado() {
        LocalDateTime inicioDomingo = LocalDateTime.of(2026, 12, 6, 10, 0); // Domingo
        LocalDateTime finDomingo = LocalDateTime.of(2026, 12, 6, 10, 30);

        assertThrows(
                ConflictoException.class,
                () -> reglasAgenda.validarHorario(configPorDefecto, inicioDomingo, finDomingo)
        );
    }

    @Test
    void calculaHorariosLibresExcluyendoCrucesYPermitiendoBordeExacto() {
        ConfiguracionSalon config = new ConfiguracionSalon(LocalTime.of(9, 0), LocalTime.of(12, 0), false, 15);
        LocalDate fecha = LocalDate.of(2026, 12, 2);
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 1, 8, 0);

        Cita citaOcupada = new Cita();
        citaOcupada.setInicio(LocalDateTime.of(2026, 12, 2, 10, 0));
        citaOcupada.setFin(LocalDateTime.of(2026, 12, 2, 10, 45));

        List<LocalTime> libres = reglasAgenda.calcularHorariosLibres(
                config,
                fecha,
                30,
                List.of(citaOcupada),
                ahora
        );

        // 09:30-10:00 toca borde exacto sin cruzarse; 09:45, 10:00, 10:15, 10:30 sí se cruzan;
        // 10:45-11:15 toca borde exacto 10:45 sin cruzarse; 11:30-12:00 es el último que cabe antes de las 12:00
        assertEquals(
                List.of(
                        LocalTime.of(9, 0),
                        LocalTime.of(9, 15),
                        LocalTime.of(9, 30),
                        LocalTime.of(10, 45),
                        LocalTime.of(11, 0),
                        LocalTime.of(11, 15),
                        LocalTime.of(11, 30)
                ),
                libres
        );
        assertFalse(reglasAgenda.seCruzan(
                LocalDateTime.of(2026, 12, 2, 10, 0),
                LocalDateTime.of(2026, 12, 2, 10, 45),
                LocalDateTime.of(2026, 12, 2, 10, 45),
                LocalDateTime.of(2026, 12, 2, 11, 15)
        ));
    }

    @Test
    void devuelveListaVaciaParaDiaCerrado() {
        LocalDate domingo = LocalDate.of(2026, 12, 6);
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 1, 8, 0);

        List<LocalTime> libres = reglasAgenda.calcularHorariosLibres(
                configPorDefecto,
                domingo,
                30,
                List.of(),
                ahora
        );

        assertTrue(libres.isEmpty());
    }

    @Test
    void hoyNoOfreceHorasPasadas() {
        LocalDate hoy = LocalDate.of(2026, 12, 2);
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 2, 16, 10);

        List<LocalTime> libres = reglasAgenda.calcularHorariosLibres(
                configPorDefecto,
                hoy,
                60,
                List.of(),
                ahora
        );

        assertEquals(
                List.of(
                        LocalTime.of(16, 30),
                        LocalTime.of(17, 0),
                        LocalTime.of(17, 30),
                        LocalTime.of(18, 0)
                ),
                libres
        );
    }
}
