package com.devsenior.sillon.cita;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.devsenior.sillon.compartido.Textos;
import com.devsenior.sillon.salon.Salon;

/**
 * Lo que necesita el recordatorio. "datos" lo escribe Java, con una línea por dato, para que la IA solo redacte.
 * El nombre del cliente va aparte: pudo escribirlo cualquiera al reservar en línea.
 */
record DatosRecordatorio(String salonNombre, String clienteNombre, String clienteTelefono, String datos) {

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CO"));

    static DatosRecordatorio de(Cita cita) {
        Salon salon = cita.getSalon();
        // La duración sale de la cita y no del servicio, que pudo cambiar después de agendar
        long minutos = Duration.between(cita.getInicio(), cita.getFin()).toMinutes();
        String datos = String.join("\n",
                "Servicio: " + Textos.enUnaLinea(cita.getServicio().getNombre()) + " (" + minutos + " minutos)",
                "Estilista: " + Textos.enUnaLinea(cita.getEstilista().getNombre()),
                "Fecha: " + describirFecha(cita.getInicio().toLocalDate()),
                "Hora: " + ReglasAgenda.describirHora(cita.getInicio().toLocalTime()),
                "Valor: " + Textos.pesos(cita.getPrecio()),
                "Dirección: " + Textos.enUnaLinea(salon.getDireccion() + ", " + salon.getCiudad()));
        return new DatosRecordatorio(Textos.enUnaLinea(salon.getNombre()),
                Textos.enUnaLinea(cita.getCliente().getNombre()), cita.getCliente().getTelefono(), datos);
    }

    /** Ejemplo: "martes 20 de octubre". */
    private static String describirFecha(LocalDate fecha) {
        return FECHA.format(fecha);
    }
}
