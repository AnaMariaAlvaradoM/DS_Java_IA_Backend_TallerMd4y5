package com.devsenior.sillon.cita.service;

import com.devsenior.sillon.cita.model.Cita;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class ReglasAgenda {

    public void validarHorario(LocalDateTime inicio, LocalDateTime fin, ConfiguracionSalon configuracion) {
        String horario = configuracion.getHoraApertura() + " a " + configuracion.getHoraCierre();

        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY && !configuracion.isAbreDomingo()) {
            throw new ReglaDeNegocioException(
                    "El salón no atiende los domingos. Horario de atención: " + horario);
        }

        if (!inicio.toLocalDate().equals(fin.toLocalDate())) {
            throw new ReglaDeNegocioException(
                    "La cita debe iniciar y terminar el mismo día dentro del horario del salón (" + horario + ")");
        }

        if (inicio.toLocalTime().isBefore(configuracion.getHoraApertura())
                || fin.toLocalTime().isAfter(configuracion.getHoraCierre())) {
            throw new ReglaDeNegocioException(
                    "La cita está fuera del horario de atención del salón (" + horario + ")");
        }
    }

    public boolean seCruzan(LocalDateTime inicioA, LocalDateTime finA,
                            LocalDateTime inicioB, LocalDateTime finB) {
        return inicioA.isBefore(finB) && finA.isAfter(inicioB);
    }

    public List<LocalTime> calcularHorariosLibres(LocalDate fecha,
                                                  int duracionMinutos,
                                                  ConfiguracionSalon configuracion,
                                                  List<Cita> citasExistentes,
                                                  LocalDateTime ahora) {
        if (fecha.getDayOfWeek() == DayOfWeek.SUNDAY && !configuracion.isAbreDomingo()) {
            return List.of();
        }

        List<Cita> citasOcupadas = citasExistentes == null ? List.of() : citasExistentes.stream()
                .filter(cita -> cita.getEstado() != null && cita.getEstado().ocupaAgenda())
                .toList();

        List<LocalTime> disponibles = new ArrayList<>();
        LocalDateTime limiteCierre = LocalDateTime.of(fecha, configuracion.getHoraCierre());
        LocalDateTime candidatoInicio = LocalDateTime.of(fecha, configuracion.getHoraApertura());

        while (!candidatoInicio.plusMinutes(duracionMinutos).isAfter(limiteCierre)) {
            LocalDateTime inicioSlot = candidatoInicio;
            LocalDateTime finSlot = inicioSlot.plusMinutes(duracionMinutos);

            boolean enElPasado = inicioSlot.isBefore(ahora);
            boolean seCruza = !enElPasado && citasOcupadas.stream()
                    .anyMatch(cita -> seCruzan(inicioSlot, finSlot, cita.getInicio(), cita.getFin()));

            if (!enElPasado && !seCruza) {
                disponibles.add(inicioSlot.toLocalTime());
            }

            candidatoInicio = inicioSlot.plusMinutes(configuracion.getIntervaloMinutos());
        }

        return disponibles;
    }
}
