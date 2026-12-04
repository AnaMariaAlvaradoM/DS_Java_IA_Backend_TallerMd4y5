package com.devsenior.sillon.publico;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.Usuario;

@Component
public class PublicoMapper {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    public CatalogoSalonResponse toCatalogo(Salon salon, List<Servicio> servicios,
                                            List<Usuario> estilistas) {
        return new CatalogoSalonResponse(
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                horario(salon.getConfiguracion()),
                servicios.stream().map(this::toServicio).toList(),
                estilistas.stream().map(this::toEstilista).toList());
    }

    public DisponibilidadResponse toDisponibilidad(LocalDate fecha, Servicio servicio, Usuario estilista,
                                                   List<LocalTime> horariosLibres) {
        return new DisponibilidadResponse(
                fecha,
                new DisponibilidadResponse.ServicioResumen(servicio.getId(), servicio.getNombre()),
                new DisponibilidadResponse.EstilistaResumen(estilista.getId(), estilista.getNombre()),
                servicio.getDuracionMinutos(),
                horariosLibres.stream().map(hora -> hora.format(FORMATO_HORA)).toList());
    }

    private ServicioPublicoResponse toServicio(Servicio servicio) {
        return new ServicioPublicoResponse(servicio.getId(), servicio.getNombre(),
                servicio.getDescripcion(), servicio.getDuracionMinutos(), servicio.getPrecio());
    }

    private EstilistaPublicoResponse toEstilista(Usuario estilista) {
        List<Long> servicioIds = estilista.getServicios().stream()
                .filter(Servicio::isActivo)
                .map(Servicio::getId)
                .filter(Objects::nonNull)
                .sorted()
                .toList();
        return new EstilistaPublicoResponse(estilista.getId(), estilista.getNombre(), servicioIds);
    }

    private String horario(ConfiguracionSalon configuracion) {
        String dias = configuracion.isAbreDomingos()
                ? "Lunes a domingo"
                : "Lunes a sábado (domingos cerrado)";
        return dias + ", de " + hora12(configuracion.getHoraApertura()) + " a "
                + hora12(configuracion.getHoraCierre());
    }

    private String hora12(LocalTime hora) {
        int hora12 = hora.getHour() % 12;
        if (hora12 == 0) {
            hora12 = 12;
        }
        String sufijo = hora.getHour() < 12 ? "a. m." : "p. m.";
        return hora12 + ":" + String.format("%02d", hora.getMinute()) + " " + sufijo;
    }
}
