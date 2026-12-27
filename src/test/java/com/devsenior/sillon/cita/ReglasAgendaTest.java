package com.devsenior.sillon.cita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;

class ReglasAgendaTest {

    private static final LocalDate MARTES = LocalDate.of(2026, 10, 20);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 10, 25);
    private static final LocalDateTime DIA_ANTERIOR = MARTES.minusDays(1).atTime(12, 0);

    private final ReglasAgenda reglas = new ReglasAgenda();
    private final ConfiguracionSalon horario = ConfiguracionSalon.porDefecto();

    @ParameterizedTest(name = "{0} por {1} minutos cabe en el horario")
    @CsvSource({"08:00, 45", "18:15, 45", "10:00, 480"})
    void aceptaCitasDentroDelHorario(LocalTime inicio, int minutos) {
        assertThatCode(() -> reglas.validarHorario(horario, cita(MARTES, inicio, minutos)))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0} por {1} minutos no cabe en el horario")
    @CsvSource({"07:59, 45", "18:45, 45", "19:00, 15", "23:30, 45"})
    void rechazaCitasFueraDelHorarioYDiceCualEs(LocalTime inicio, int minutos) {
        Intervalo cita = cita(MARTES, inicio, minutos);

        assertThatThrownBy(() -> reglas.validarHorario(horario, cita))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.");
    }

    @Test
    void elDomingoSoloSeAgendaSiElSalonAbre() {
        Intervalo cita = cita(DOMINGO, LocalTime.of(10, 0), 45);

        assertThatThrownBy(() -> reglas.validarHorario(horario, cita)).isInstanceOf(ReglaNegocioException.class);
        horario.setAbreDomingos(true);
        assertThatCode(() -> reglas.validarHorario(horario, cita)).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "otra cita a las {0} se cruza: {1}")
    @CsvSource({"09:15, false", "09:30, true", "10:00, true", "10:30, true", "10:45, false"})
    void detectaLosCruces(LocalTime inicio, boolean seCruza) {
        Intervalo valentina = cita(MARTES, LocalTime.of(10, 0), 45);

        assertThat(cita(MARTES, inicio, 45).seCruzaCon(valentina)).isEqualTo(seCruza);
    }

    @Test
    void lasHorasLibresDescartanLasQueSeCruzan() {
        List<Intervalo> ocupados = List.of(cita(MARTES, LocalTime.of(10, 0), 45));

        List<LocalTime> libres = reglas.horariosLibres(horario, MARTES, 45, ocupados, DIA_ANTERIOR);

        assertThat(libres).startsWith(LocalTime.of(8, 0))
                .contains(LocalTime.of(9, 0), LocalTime.of(11, 0))
                .doesNotContain(LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30))
                .endsWith(LocalTime.of(18, 0));
    }

    @Test
    void lasHorasLibresDescartanLasQueYaPasaron() {
        List<LocalTime> libres =
                reglas.horariosLibres(horario, MARTES, 45, List.of(), MARTES.atTime(15, 1));

        assertThat(libres).startsWith(LocalTime.of(15, 30));
    }

    @Test
    void unDomingoCerradoNoTieneHorasLibres() {
        assertThat(reglas.horariosLibres(horario, DOMINGO, 45, List.of(), DIA_ANTERIOR)).isEmpty();
    }

    private static Intervalo cita(LocalDate dia, LocalTime inicio, int minutos) {
        return new Intervalo(dia.atTime(inicio), dia.atTime(inicio).plusMinutes(minutos));
    }
}
