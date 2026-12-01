package com.devsenior.sillon.cita;

import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Reglas puras de agenda (horario del salón, detección de cruces y cálculo de horas libres)
 * sin dependencias de base de datos.
 */
@Component
public class ReglasAgenda {

    /**
     * Verifica que el intervalo {@code [inicio, fin)} ocurra en un día habilitado y dentro del horario del salón.
     */
    public void validarHorario(ConfiguracionSalon config, LocalDateTime inicio, LocalDateTime fin) {
        String descripcionHorario = describirHorario(config);
        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY && !config.isAbreDomingos()) {
            throw new ConflictoException("El salón no atiende los domingos. " + descripcionHorario);
        }
        if (!inicio.toLocalDate().equals(fin.toLocalDate())) {
            throw new ConflictoException("La cita debe iniciar y terminar el mismo día. " + descripcionHorario);
        }
        LocalTime horaInicio = inicio.toLocalTime();
        LocalTime horaFin = fin.toLocalTime();
        if (horaInicio.isBefore(config.getHoraApertura()) || horaFin.isAfter(config.getHoraCierre())) {
            throw new ConflictoException("La cita está fuera del horario del salón. " + descripcionHorario);
        }
    }

    /**
     * Calcula las horas de inicio disponibles para {@code fecha} donde el servicio cabe antes del cierre,
     * no está en el pasado respecto a {@code ahora} y no se cruza con {@code citasOcupadas}.
     */
    public List<LocalTime> calcularHorariosLibres(
            ConfiguracionSalon config,
            LocalDate fecha,
            int duracionMinutos,
            List<Cita> citasOcupadas,
            LocalDateTime ahora
    ) {
        if (fecha.getDayOfWeek() == DayOfWeek.SUNDAY && !config.isAbreDomingos()) {
            return List.of();
        }
        if (!config.getHoraApertura().isBefore(config.getHoraCierre())
                || duracionMinutos <= 0
                || config.getIntervaloMinutos() <= 0) {
            return List.of();
        }

        LocalDateTime cierre = fecha.atTime(config.getHoraCierre());
        LocalDateTime cursor = fecha.atTime(config.getHoraApertura());
        List<LocalTime> horariosLibres = new ArrayList<>();

        while (!cursor.plusMinutes(duracionMinutos).isAfter(cierre)) {
            LocalDateTime finSlot = cursor.plusMinutes(duracionMinutos);
            if (!cursor.isBefore(ahora) && !seCruzaConAlguna(cursor, finSlot, citasOcupadas)) {
                horariosLibres.add(cursor.toLocalTime());
            }
            cursor = cursor.plusMinutes(config.getIntervaloMinutos());
        }

        return horariosLibres;
    }

    /**
     * Regla exacta de cruce de intervalos semiabiertos: dos citas que comparten frontera exacta no se cruzan.
     */
    public boolean seCruzan(
            LocalDateTime inicio1,
            LocalDateTime fin1,
            LocalDateTime inicio2,
            LocalDateTime fin2
    ) {
        return inicio1.isBefore(fin2) && fin1.isAfter(inicio2);
    }

    private boolean seCruzaConAlguna(LocalDateTime inicio, LocalDateTime fin, List<Cita> citasOcupadas) {
        if (citasOcupadas == null || citasOcupadas.isEmpty()) {
            return false;
        }
        return citasOcupadas.stream()
                .anyMatch(cita -> seCruzan(inicio, fin, cita.getInicio(), cita.getFin()));
    }

    private String describirHorario(ConfiguracionSalon config) {
        String dias = config.isAbreDomingos() ? "Lunes a domingo" : "Lunes a sábado (domingos cerrado)";
        return "Horario del salón: " + dias + ", de " + config.getHoraApertura() + " a " + config.getHoraCierre();
    }
}
