package com.devsenior.sillon.cita;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;

/** Solo lectura: Java calcula y redacta los datos; la IA nunca los inventa. */
@Service
public class ArmadorDatosRecordatorio {

    private static final Locale CO = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", CO);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("h:mm a", CO);

    private final CitaRepositorio citas;

    public ArmadorDatosRecordatorio(CitaRepositorio citas) {
        this.citas = citas;
    }

    @Transactional(readOnly = true)
    public DatosRecordatorio armar(Long salonId, Long citaId) {
        Cita cita = citas.findByIdAndSalonId(citaId, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));
        if (!cita.getEstado().ocupaAgenda()) {
            throw new ReglaNegocioException("Solo se puede recordar una cita PENDIENTE o CONFIRMADA");
        }

        Salon salon = cita.getSalon();
        String lineas = String.join("\n",
                "Servicio: " + cita.getServicio().getNombre() + " (" + cita.getServicio().getDuracionMinutos()
                        + " minutos)",
                "Estilista: " + cita.getEstilista().getNombre(),
                "Fecha: " + FECHA.format(cita.getInicio()),
                "Hora: " + sinEspaciosEspeciales(HORA.format(cita.getInicio())),
                "Valor: $" + NumberFormat.getIntegerInstance(CO).format(cita.getPrecio()),
                "Dirección: " + salon.getDireccion() + ", " + salon.getCiudad());

        return new DatosRecordatorio(salon.getNombre(), cita.getCliente().getNombre(),
                cita.getCliente().getTelefono(), lineas);
    }

    /** Java separa "a. m." con un espacio que no se ve; se cambia por un espacio normal. */
    private String sinEspaciosEspeciales(String texto) {
        return texto.replace('\u00A0', ' ').replace('\u202F', ' ');
    }
}
