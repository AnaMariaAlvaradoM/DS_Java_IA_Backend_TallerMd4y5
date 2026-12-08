package com.devsenior.sillon.cita;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.salon.Salon;

@Component
public class CitaMapper {

    private static final Locale ESPANOL_COLOMBIA = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern(
            "EEEE d 'de' MMMM", ESPANOL_COLOMBIA);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern(
            "h:mm a", ESPANOL_COLOMBIA);

    public CitaResponse toResponse(Cita cita) {
        return new CitaResponse(
                cita.getId(),
                cita.getInicio(),
                cita.getFin(),
                cita.getEstado(),
                cita.getOrigen(),
                cita.getPrecio(),
                cita.getServicio().getId(),
                cita.getServicio().getNombre(),
                cita.getEstilista().getId(),
                cita.getEstilista().getNombre(),
                cita.getCliente().getNombre(),
                cita.getCliente().getTelefono(),
                cita.getNota(),
                cita.getFechaCreacion(),
                cita.getFechaActualizacion());
    }

    public DatosRecordatorio toDatosRecordatorio(Cita cita) {
        String datos = String.join("\n",
                "Servicio: " + cita.getServicio().getNombre()
                        + " (" + cita.getServicio().getDuracionMinutos() + " minutos)",
                "Estilista: " + cita.getEstilista().getNombre(),
                "Fecha: " + formatearFecha(cita.getInicio()),
                "Hora: " + formatearHora(cita.getInicio()),
                "Valor: " + formatearValor(cita.getPrecio()),
                "Dirección: " + formatearDireccion(cita.getSalon()));

        return new DatosRecordatorio(
                cita.getId(),
                cita.getSalon().getNombre(),
                cita.getCliente().getNombre(),
                cita.getCliente().getTelefono(),
                datos);
    }

    private String formatearFecha(LocalDateTime fecha) {
        return fecha.format(FECHA);
    }

    private String formatearHora(LocalDateTime fecha) {
        return fecha.format(HORA)
                .replace('\u202F', ' ')
                .replace('\u00A0', ' ')
                .replace('\u2007', ' ');
    }

    private String formatearValor(int valor) {
        return String.format(ESPANOL_COLOMBIA, "$%,d", valor);
    }

    private String formatearDireccion(Salon salon) {
        String direccion = salon.getDireccion();
        String ciudad = salon.getCiudad();
        if (direccion == null || direccion.isBlank()) {
            return ciudad == null || ciudad.isBlank() ? "Sin dirección registrada" : ciudad;
        }
        if (ciudad == null || ciudad.isBlank()) {
            return direccion;
        }
        return direccion + ", " + ciudad;
    }
}
