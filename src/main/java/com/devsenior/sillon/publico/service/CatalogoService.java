package com.devsenior.sillon.publico.service;

import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.publico.dto.RespuestaCatalogoPublico;
import com.devsenior.sillon.publico.dto.RespuestaEstilistaPublico;
import com.devsenior.sillon.publico.dto.RespuestaServicioPublico;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.servicio.repository.ServicioRepository;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.NumberFormat;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Arma el catálogo público de un salón a partir de su slug sin exponer datos privados.
 */
@Service
@Transactional(readOnly = true)
public class CatalogoService {

    private static final Locale LOCALE_COLOMBIA = Locale.forLanguageTag("es-CO");

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;

    public CatalogoService(
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Obtiene el catálogo público de un salón por su slug.
     */
    public RespuestaCatalogoPublico obtenerPorSlug(String slug) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        List<RespuestaServicioPublico> servicios = servicioRepository
                .findBySalonIdAndActivoTrueOrderByNombreAsc(salon.getId())
                .stream()
                .map(this::aServicioPublico)
                .toList();

        List<RespuestaEstilistaPublico> estilistas = usuarioRepository
                .findBySalonIdAndRolAndActivoTrueOrderByNombreAsc(salon.getId(), Rol.ESTILISTA)
                .stream()
                .map(this::aEstilistaPublico)
                .toList();

        return new RespuestaCatalogoPublico(
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                formatearHorario(salon.getConfiguracion()),
                servicios,
                estilistas
        );
    }

    private RespuestaServicioPublico aServicioPublico(Servicio servicio) {
        return new RespuestaServicioPublico(
                servicio.getId(),
                servicio.getNombre(),
                servicio.getDescripcion(),
                servicio.getDuracionMinutos(),
                servicio.getPrecio()
        );
    }

    private RespuestaEstilistaPublico aEstilistaPublico(Usuario estilista) {
        List<Long> servicioIds = estilista.getServicios().stream()
                .filter(Servicio::isActivo)
                .map(Servicio::getId)
                .sorted()
                .toList();

        return new RespuestaEstilistaPublico(
                estilista.getId(),
                estilista.getNombre(),
                servicioIds
        );
    }

    /**
     * Construye el texto del catálogo de servicios activos de un salón (una línea por servicio).
     */
    public String formatearCatalogo(Long salonId) {
        List<Servicio> serviciosActivos = servicioRepository.findBySalonIdAndActivoTrueOrderByNombreAsc(salonId);
        if (serviciosActivos.isEmpty()) {
            return "No hay servicios activos disponibles en este momento.";
        }
        NumberFormat formatoMoneda = NumberFormat.getIntegerInstance(LOCALE_COLOMBIA);
        return serviciosActivos.stream()
                .map(servicio -> String.format(
                        "- %s: %d minutos, $%s",
                        servicio.getNombre(),
                        servicio.getDuracionMinutos(),
                        formatoMoneda.format(servicio.getPrecio())
                ))
                .collect(Collectors.joining("\n"));
    }

    /**
     * Formatea el horario de atención del salón en texto legible.
     */
    public String formatearHorario(ConfiguracionSalon configuracion) {
        String dias = configuracion.isAbreDomingo()
                ? "Lunes a domingo"
                : "Lunes a sábado (domingos cerrado)";

        return String.format(
                "%s, de %s a %s",
                dias,
                formatearHora(configuracion.getHoraApertura()),
                formatearHora(configuracion.getHoraCierre())
        );
    }

    private String formatearHora(LocalTime hora) {
        int hora24 = hora.getHour();
        int minuto = hora.getMinute();
        String periodo = hora24 < 12 ? "a. m." : "p. m.";
        int hora12 = hora24 % 12;
        if (hora12 == 0) {
            hora12 = 12;
        }
        return String.format("%d:%02d %s", hora12, minuto, periodo);
    }
}
