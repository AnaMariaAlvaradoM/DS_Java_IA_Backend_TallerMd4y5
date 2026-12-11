package com.devsenior.sillon.cita;

import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.compartido.excepciones.ReglaNegocioException;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class ReglasAgenda {

    private final Clock clock;

    public ReglasAgenda(Clock clock) {
        this.clock = clock;
    }

    public void validarHorario(
            ConfiguracionSalon configuracion,
            LocalDateTime inicio,
            LocalDateTime fin) {

        boolean horarioValido =
                esDiaDeAtencion(configuracion, inicio.toLocalDate())
                        && inicio.toLocalDate().equals(fin.toLocalDate())
                        && fin.isAfter(inicio)
                        && !inicio.toLocalTime().isBefore(
                        configuracion.getHoraApertura())
                        && !fin.toLocalTime().isAfter(
                        configuracion.getHoraCierre());

        if (!horarioValido) {
            throw new ReglaNegocioException(
                    "La cita debe respetar el horario del salón: "
                            + configuracion.getHoraApertura()
                            + " a "
                            + configuracion.getHoraCierre()
                            + (configuracion.isAbreDomingos()
                            ? ", todos los días"
                            : ", de lunes a sábado")
            );
        }
    }

    public boolean esDiaDeAtencion(
            ConfiguracionSalon configuracion,
            LocalDate fecha) {

        return fecha.getDayOfWeek() != DayOfWeek.SUNDAY
                || configuracion.isAbreDomingos();
    }

    public boolean seCruzan(
            LocalDateTime inicioA,
            LocalDateTime finA,
            LocalDateTime inicioB,
            LocalDateTime finB) {

        return inicioA.isBefore(finB)
                && finA.isAfter(inicioB);
    }

    public List<LocalTime> calcularHorariosLibres(
            ConfiguracionSalon configuracion,
            LocalDate fecha,
            int duracionMinutos,
            List<Cita> citas) {

        List<LocalTime> horariosLibres = new ArrayList<>();

        if (!esDiaDeAtencion(configuracion, fecha)) {
            return horariosLibres;
        }

        LocalDateTime ahora = LocalDateTime.now(clock);

        LocalDateTime inicio = fecha.atTime(
                configuracion.getHoraApertura());

        LocalDateTime cierre = fecha.atTime(
                configuracion.getHoraCierre());

        while (!inicio.plusMinutes(duracionMinutos)
                .isAfter(cierre)) {

            LocalDateTime inicioCandidato = inicio;

            LocalDateTime finCandidato =
                    inicio.plusMinutes(duracionMinutos);

            boolean hayCruce = citas.stream()
                    .filter(cita -> cita.getEstado().ocupaAgenda())
                    .anyMatch(cita -> seCruzan(
                            inicioCandidato,
                            finCandidato,
                            cita.getInicio(),
                            cita.getFin()
                    ));

            if (!inicioCandidato.isBefore(ahora) && !hayCruce) {

                horariosLibres.add(
                        inicioCandidato.toLocalTime());
            }

            inicio = inicio.plusMinutes(
                    configuracion.getIntervaloMinutos());
        }

        return horariosLibres;
    }
}