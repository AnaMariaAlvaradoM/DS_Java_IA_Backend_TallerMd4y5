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

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    public void validarHorario(ConfiguracionSalon configuracion, LocalDateTime inicio, LocalDateTime fin) {
        if (!inicio.toLocalDate().equals(fin.toLocalDate())) {
            throw new ReglaNegocioException("La cita debe empezar y terminar el mismo día");
        }
        if (!abreElDia(configuracion, inicio.getDayOfWeek())) {
            throw new ReglaNegocioException("El salón no atiende los " + nombreDia(inicio.getDayOfWeek())
                    + ". Horario de atención: " + horario(configuracion));
        }

        LocalDateTime apertura = inicio.toLocalDate().atTime(configuracion.getHoraApertura());
        LocalDateTime cierre = inicio.toLocalDate().atTime(configuracion.getHoraCierre());
        if (inicio.isBefore(apertura) || fin.isAfter(cierre)) {
            throw new ReglaNegocioException("La cita debe estar dentro del horario de atención: "
                    + horario(configuracion));
        }
    }

    public List<LocalTime> calcularHorariosLibres(ConfiguracionSalon configuracion, LocalDate fecha,
                                                  int duracionMinutos, LocalDateTime ahora,
                                                  List<Cita> citas) {
        if (configuracion.getIntervaloMinutos() <= 0 || !abreElDia(configuracion, fecha.getDayOfWeek())) {
            return List.of();
        }

        List<Cita> ocupadas = citas.stream()
                .filter(cita -> cita.getEstado() != null && cita.getEstado().ocupaAgenda())
                .toList();
        List<LocalTime> libres = new ArrayList<>();

        LocalDateTime apertura = fecha.atTime(configuracion.getHoraApertura());
        LocalDateTime cierre = fecha.atTime(configuracion.getHoraCierre());
        for (LocalDateTime inicio = apertura;
             !inicio.plusMinutes(duracionMinutos).isAfter(cierre);
             inicio = inicio.plusMinutes(configuracion.getIntervaloMinutos())) {
            LocalDateTime inicioSlot = inicio;
            LocalDateTime fin = inicioSlot.plusMinutes(duracionMinutos);
            if (inicioSlot.isBefore(ahora)) {
                continue;
            }
            boolean cruza = ocupadas.stream()
                    .anyMatch(cita -> cita.getInicio().isBefore(fin) && cita.getFin().isAfter(inicioSlot));
            if (!cruza) {
                libres.add(inicioSlot.toLocalTime());
            }
        }
        return libres;
    }

    private boolean abreElDia(ConfiguracionSalon configuracion, DayOfWeek dia) {
        return dia != DayOfWeek.SUNDAY || configuracion.isAbreDomingos();
    }

    private String horario(ConfiguracionSalon configuracion) {
        return configuracion.getHoraApertura().format(FORMATO_HORA) + " a "
                + configuracion.getHoraCierre().format(FORMATO_HORA);
    }

    private String nombreDia(DayOfWeek dia) {
        return switch (dia) {
            case MONDAY -> "lunes";
            case TUESDAY -> "martes";
            case WEDNESDAY -> "miércoles";
            case THURSDAY -> "jueves";
            case FRIDAY -> "viernes";
            case SATURDAY -> "sábados";
            case SUNDAY -> "domingos";
        };
    }
}
