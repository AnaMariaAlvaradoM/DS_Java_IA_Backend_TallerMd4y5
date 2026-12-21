package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.DatosCitaVerificada;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Formatea los seis datos verificados de una cita en español de Colombia para el prompt de recordatorio.
 */
@Component
public class FormateadorDatosCita {

    private static final Locale LOCALE_COLOMBIA = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", LOCALE_COLOMBIA);
    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("h:mm a", LOCALE_COLOMBIA);

    public String formatear(DatosCitaVerificada datos) {
        String fecha = FORMATO_FECHA.format(datos.inicio()).toLowerCase(LOCALE_COLOMBIA);
        String hora = FORMATO_HORA.format(datos.inicio())
                .replace('\u00A0', ' ')
                .replace('\u202F', ' ');

        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(LOCALE_COLOMBIA);
        simbolos.setGroupingSeparator('.');
        DecimalFormat formatoPrecio = new DecimalFormat("#,##0", simbolos);
        formatoPrecio.setGroupingUsed(true);
        String precio = "$" + formatoPrecio.format(datos.precio());

        return String.join("\n",
                "Servicio: " + datos.servicioNombre() + " (" + datos.duracionMinutos() + " minutos)",
                "Estilista: " + datos.estilistaNombre(),
                "Fecha: " + fecha,
                "Hora: " + hora,
                "Valor: " + precio,
                "Dirección: " + datos.salonDireccion() + ", " + datos.salonCiudad()
        );
    }
}
