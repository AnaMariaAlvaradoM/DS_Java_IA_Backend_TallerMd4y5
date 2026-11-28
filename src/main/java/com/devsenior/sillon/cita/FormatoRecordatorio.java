package com.devsenior.sillon.cita;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.devsenior.sillon.publico.CatalogoService;

/**
 * Escribe los datos verificados de una cita en español de Colombia, una línea por dato.
 */
final class FormatoRecordatorio {

    private static final Locale ESPANOL_COLOMBIA = new Locale("es", "CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ESPANOL_COLOMBIA);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("h:mm a", ESPANOL_COLOMBIA);

    private FormatoRecordatorio() {
    }

    static String datos(Cita cita) {
        return String.join("\n",
                "Servicio: " + cita.getServicio().getNombre() + " (" + cita.getServicio().getDuracionMinutos() + " minutos)",
                "Estilista: " + cita.getEstilista().getNombre(),
                "Fecha: " + fecha(cita.getInicio()),
                "Hora: " + hora(cita.getInicio()),
                "Valor: " + CatalogoService.formatoPesos(cita.getPrecio()),
                "Dirección: " + cita.getSalon().getDireccion() + ", " + cita.getSalon().getCiudad());
    }

    /**
     * "martes 20 de octubre".
     */
    static String fecha(LocalDateTime fechaHora) {
        return FECHA.format(fechaHora);
    }

    /**
     * "10:30 a. m.". Java separa "a. m." con un espacio especial que no se ve (U+202F o U+00A0): se reemplaza
     * por un espacio normal para que una búsqueda de "10:30 a. m." no falle sin razón aparente.
     */
    static String hora(LocalDateTime fechaHora) {
        return HORA.format(fechaHora).replace(' ', ' ').replace(' ', ' ');
    }
}
