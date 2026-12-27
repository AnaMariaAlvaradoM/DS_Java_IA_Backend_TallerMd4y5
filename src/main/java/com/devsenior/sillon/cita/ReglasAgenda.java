package com.devsenior.sillon.cita;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;

/** Reglas de horario de la agenda. No usa la base de datos: recibe todo lo que necesita. */
@Component
public class ReglasAgenda {

    /** La cita debe empezar y terminar el mismo día, dentro del horario del salón (409). */
    public void validarHorario(ConfiguracionSalon configuracion, Intervalo cita) {
        LocalDate dia = cita.inicio().toLocalDate();
        boolean dentroDelHorario = atiende(configuracion, dia)
                && !cita.inicio().isBefore(dia.atTime(configuracion.getHoraApertura()))
                && !cita.fin().isAfter(dia.atTime(configuracion.getHoraCierre()));
        if (!dentroDelHorario) {
            throw new ReglaNegocioException("La cita debe empezar y terminar dentro del horario del salón: "
                    + describirHorario(configuracion));
        }
    }

    /**
     * Recorre el día desde la apertura, de intervalo en intervalo, y deja las horas en las que el servicio
     * cabe completo, no se cruza con una cita ocupada y no han pasado.
     */
    public List<LocalTime> horariosLibres(ConfiguracionSalon configuracion, LocalDate dia, int duracionMinutos,
            List<Intervalo> ocupados, LocalDateTime ahora) {
        List<LocalTime> libres = new ArrayList<>();
        if (!atiende(configuracion, dia)) {
            return libres;
        }
        LocalDateTime cierre = dia.atTime(configuracion.getHoraCierre());
        LocalDateTime inicio = dia.atTime(configuracion.getHoraApertura());
        while (!inicio.plusMinutes(duracionMinutos).isAfter(cierre)) {
            Intervalo posible = new Intervalo(inicio, inicio.plusMinutes(duracionMinutos));
            if (!inicio.isBefore(ahora) && ocupados.stream().noneMatch(posible::seCruzaCon)) {
                libres.add(inicio.toLocalTime());
            }
            inicio = inicio.plusMinutes(configuracion.getIntervaloMinutos());
        }
        return libres;
    }

    /** Ejemplo: "Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.". */
    public String describirHorario(ConfiguracionSalon configuracion) {
        String dias = configuracion.isAbreDomingos() ? "Todos los días" : "Lunes a sábado (domingos cerrado)";
        return dias + ", de " + describirHora(configuracion.getHoraApertura()) + " a "
                + describirHora(configuracion.getHoraCierre());
    }

    private static boolean atiende(ConfiguracionSalon configuracion, LocalDate dia) {
        return configuracion.isAbreDomingos() || dia.getDayOfWeek() != DayOfWeek.SUNDAY;
    }

    /** Ejemplo: "10:30 a. m.", con espacios normales. */
    static String describirHora(LocalTime hora) {
        int doce = hora.getHour() % 12 == 0 ? 12 : hora.getHour() % 12;
        return "%d:%02d %s".formatted(doce, hora.getMinute(), hora.getHour() < 12 ? "a. m." : "p. m.");
    }
}
