package com.devsenior.sillon.salon;

import java.time.LocalTime;

/**
 * Describe el horario del salón en español de Colombia:
 * "Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m."
 */
public final class TextoHorario {

    private static final int MEDIODIA = 12;

    private TextoHorario() {
    }

    public static String describir(ConfiguracionSalon configuracion) {
        String dias = configuracion.isAbreDomingos() ? "Lunes a domingo" : "Lunes a sábado (domingos cerrado)";
        return dias + ", de " + hora(configuracion.getHoraApertura()) + " a " + hora(configuracion.getHoraCierre()) + ".";
    }

    /**
     * 10:30 → "10:30 a. m."; 19:00 → "7:00 p. m.". Se arma a mano con espacios normales, porque el formato
     * de Java para es-CO separa "a. m." con un espacio invisible.
     */
    public static String hora(LocalTime hora) {
        int hora12 = hora.getHour() % MEDIODIA == 0 ? MEDIODIA : hora.getHour() % MEDIODIA;
        String sufijo = hora.getHour() < MEDIODIA ? "a. m." : "p. m.";
        return hora12 + ":" + String.format("%02d", hora.getMinute()) + " " + sufijo;
    }
}
