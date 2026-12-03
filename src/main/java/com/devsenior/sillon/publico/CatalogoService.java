package com.devsenior.sillon.publico;

import com.devsenior.sillon.chat.dto.ConocimientoSalonChat;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.publico.dto.CatalogoPublicoResponse;
import com.devsenior.sillon.publico.dto.EstilistaPublicoDto;
import com.devsenior.sillon.publico.dto.ServicioPublicoDto;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.UsuarioRepository;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso público para consultar el catálogo de un salón y formatear su horario de atención.
 */
@Service
public class CatalogoService {

    private static final Locale LOCALE_COLOMBIA = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter FORMATO_HORA_COLOMBIA =
            DateTimeFormatter.ofPattern("h:mm a", LOCALE_COLOMBIA);

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final PublicoMapper publicoMapper;

    public CatalogoService(
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            PublicoMapper publicoMapper
    ) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.publicoMapper = publicoMapper;
    }

    @Transactional(readOnly = true)
    public CatalogoPublicoResponse obtenerCatalogoPorSlug(String slug) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        List<Servicio> serviciosActivos = servicioRepository.findBySalonIdAndActivoTrue(salon.getId());
        Set<Long> idsServiciosActivos = serviciosActivos.stream()
                .map(Servicio::getId)
                .collect(Collectors.toSet());

        List<ServicioPublicoDto> serviciosDto = serviciosActivos.stream()
                .map(publicoMapper::aServicioPublico)
                .toList();

        List<EstilistaPublicoDto> estilistasDto = usuarioRepository
                .findBySalonIdAndRolAndActivoTrue(salon.getId(), Rol.ESTILISTA).stream()
                .map(estilista -> publicoMapper.aEstilistaPublico(estilista, idsServiciosActivos))
                .toList();

        String horario = formatearHorario(salon.getConfiguracion());
        return publicoMapper.aCatalogoPublico(salon, horario, serviciosDto, estilistasDto);
    }

    @Transactional(readOnly = true)
    public ConocimientoSalonChat obtenerConocimientoParaChat(String slug) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        List<Servicio> serviciosActivos = servicioRepository.findBySalonIdAndActivoTrue(salon.getId());
        String horario = formatearHorario(salon.getConfiguracion());
        String catalogo = serviciosActivos.isEmpty()
                ? "No hay servicios disponibles actualmente."
                : serviciosActivos.stream()
                        .map(servicio -> "- " + servicio.getNombre()
                                + " (" + servicio.getDuracionMinutos() + " minutos): $"
                                + servicio.getPrecio())
                        .collect(Collectors.joining("\n"));
        String direccionCompleta = salon.getDireccion() + ", " + salon.getCiudad();

        return new ConocimientoSalonChat(
                salon.getId(),
                salon.getNombre(),
                direccionCompleta,
                horario,
                catalogo
        );
    }

    /**
     * Genera el texto legible del horario de atención en español de Colombia para el catálogo y el chatbot.
     */
    public String formatearHorario(ConfiguracionSalon config) {
        String dias = config.isAbreDomingos()
                ? "Lunes a domingo"
                : "Lunes a sábado (domingos cerrado)";
        return dias + ", de " + formatearHoraColombia(config.getHoraApertura())
                + " a " + formatearHoraColombia(config.getHoraCierre());
    }

    private String formatearHoraColombia(LocalTime hora) {
        return hora.format(FORMATO_HORA_COLOMBIA)
                .replace('\u00A0', ' ')
                .replace('\u202F', ' ');
    }
}
