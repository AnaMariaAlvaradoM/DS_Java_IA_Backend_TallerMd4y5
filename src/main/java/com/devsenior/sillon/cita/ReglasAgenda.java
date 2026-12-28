package com.devsenior.sillon.cita;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;

@Component
public class ReglasAgenda {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    public void validarHorario(ConfiguracionSalon config, LocalDateTime inicio, LocalDateTime fin) {
        String horario = "El salón atiende de " + HORA.format(config.getHoraApertura()) + " a "
                + HORA.format(config.getHoraCierre()) + (config.isAbreDomingos() ? "" : ", sin domingos");

        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY && !config.isAbreDomingos()) {
            throw new ReglaNegocioException("El salón no abre los domingos. " + horario);
        }
        if (!inicio.toLocalDate().equals(fin.toLocalDate())) {
            throw new ReglaNegocioException("La cita debe empezar y terminar el mismo día. " + horario);
        }
        if (inicio.toLocalTime().isBefore(config.getHoraApertura())
                || fin.toLocalTime().isAfter(config.getHoraCierre())) {
            throw new ReglaNegocioException("La cita queda fuera del horario del salón. " + horario);
        }
    }

    public boolean seCruzan(LocalDateTime inicioA, LocalDateTime finA, LocalDateTime inicioB, LocalDateTime finB) {
        return inicioA.isBefore(finB) && finA.isAfter(inicioB);
    }

    public List<LocalTime> horariosLibres(ConfiguracionSalon config, LocalDate fecha, int duracionMinutos,
                                          List<Cita> ocupadas, LocalDateTime ahora) {
        List<LocalTime> libres = new ArrayList<>();
        if (fecha.getDayOfWeek() == DayOfWeek.SUNDAY && !config.isAbreDomingos()) {
            return libres;
        }
        LocalDateTime cierre = fecha.atTime(config.getHoraCierre());
        LocalDateTime inicio = fecha.atTime(config.getHoraApertura());
        while (!inicio.plusMinutes(duracionMinutos).isAfter(cierre)) {
            LocalDateTime fin = inicio.plusMinutes(duracionMinutos);
            LocalDateTime inicioFinal = inicio;
            boolean pasado = inicio.isBefore(ahora);
            boolean cruzado = ocupadas.stream()
                    .anyMatch(o -> seCruzan(inicioFinal, fin, o.getInicio(), o.getFin()));
            if (!pasado && !cruzado) {
                libres.add(inicio.toLocalTime());
            }
            inicio = inicio.plusMinutes(config.getIntervaloMinutos());
        }
        return libres;
    }
}
