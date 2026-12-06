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
import com.devsenior.sillon.salon.TextoHorario;

/**
 * Reglas de agenda sin dependencias de base de datos: validar el horario y calcular los horarios libres.
 * La disponibilidad la calcula Java, nunca la IA.
 */
@Component
public class ReglasAgenda {

    /**
     * Intervalo de tiempo ya ocupado en la agenda de un estilista.
     */
    public record Intervalo(LocalDateTime inicio, LocalDateTime fin) {
    }

    /**
     * El día debe ser de atención (domingo solo si el salón abre) y la cita debe empezar y terminar el mismo
     * día, no antes de la apertura y no después del cierre.
     */
    public void validarHorario(ConfiguracionSalon configuracion, LocalDateTime inicio, LocalDateTime fin) {
        if (!abreEseDia(configuracion, inicio.toLocalDate())) {
            throw new ReglaNegocioException("El salón no abre ese día. Horario: " + TextoHorario.describir(configuracion));
        }
        boolean mismoDia = inicio.toLocalDate().equals(fin.toLocalDate());
        boolean despuesDeAbrir = !inicio.toLocalTime().isBefore(configuracion.getHoraApertura());
        boolean antesDeCerrar = !fin.toLocalTime().isAfter(configuracion.getHoraCierre());
        if (!mismoDia || !despuesDeAbrir || !antesDeCerrar) {
            throw new ReglaNegocioException("La cita está fuera del horario del salón. Horario: "
                    + TextoHorario.describir(configuracion));
        }
    }

    /**
     * Recorre desde la apertura, de intervalo en intervalo, mientras el servicio quepa completo antes del cierre.
     * Descarta las horas que se cruzan con citas ocupadas y las que ya pasaron.
     */
    public List<LocalTime> horariosLibres(ConfiguracionSalon configuracion, LocalDate fecha, int duracionMinutos,
                                          List<Intervalo> ocupados, LocalDateTime ahora) {
        List<LocalTime> libres = new ArrayList<>();
        if (!abreEseDia(configuracion, fecha)) {
            return libres;
        }
        LocalDateTime cierre = fecha.atTime(configuracion.getHoraCierre());
        LocalDateTime candidato = fecha.atTime(configuracion.getHoraApertura());
        while (!candidato.plusMinutes(duracionMinutos).isAfter(cierre)) {
            LocalDateTime fin = candidato.plusMinutes(duracionMinutos);
            if (!candidato.isBefore(ahora) && !seCruzaConAlguno(candidato, fin, ocupados)) {
                libres.add(candidato.toLocalTime());
            }
            candidato = candidato.plusMinutes(configuracion.getIntervaloMinutos());
        }
        return libres;
    }

    /**
     * Dos intervalos se cruzan si el inicio de uno es anterior al fin del otro y el fin del primero es posterior
     * al inicio del segundo. Una cita que termina a las 10:45 no se cruza con otra que empieza a las 10:45.
     */
    public static boolean seCruzan(LocalDateTime inicioA, LocalDateTime finA, LocalDateTime inicioB, LocalDateTime finB) {
        return inicioA.isBefore(finB) && finA.isAfter(inicioB);
    }

    private boolean seCruzaConAlguno(LocalDateTime inicio, LocalDateTime fin, List<Intervalo> ocupados) {
        return ocupados.stream().anyMatch(ocupado -> seCruzan(inicio, fin, ocupado.inicio(), ocupado.fin()));
    }

    private boolean abreEseDia(ConfiguracionSalon configuracion, LocalDate fecha) {
        return fecha.getDayOfWeek() != DayOfWeek.SUNDAY || configuracion.isAbreDomingos();
    }
}
