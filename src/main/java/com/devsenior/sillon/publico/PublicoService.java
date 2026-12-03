package com.devsenior.sillon.publico;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cita.Cita;
import com.devsenior.sillon.cita.CitaRepository;
import com.devsenior.sillon.cita.CitaRequest;
import com.devsenior.sillon.cita.CitaResponse;
import com.devsenior.sillon.cita.CitaService;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.ReglasAgenda;
import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@Service
public class PublicoService {

    private static final List<EstadoCita> ESTADOS_QUE_OCUPAN_AGENDA =
            List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final CitaRepository citaRepository;
    private final ReglasAgenda reglasAgenda;
    private final CitaService citaService;
    private final PublicoMapper publicoMapper;
    private final Clock reloj;

    public PublicoService(SalonRepository salonRepository,
                          ServicioRepository servicioRepository,
                          UsuarioRepository usuarioRepository,
                          CitaRepository citaRepository,
                          ReglasAgenda reglasAgenda,
                          CitaService citaService,
                          PublicoMapper publicoMapper,
                          Clock reloj) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.citaRepository = citaRepository;
        this.reglasAgenda = reglasAgenda;
        this.citaService = citaService;
        this.publicoMapper = publicoMapper;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public CatalogoSalonResponse catalogo(String slug) {
        Salon salon = salonPorSlug(slug);
        List<Servicio> servicios = servicioRepository
                .findBySalonIdAndActivoTrueOrderByNombreAsc(salon.getId());
        List<Usuario> estilistas = usuarioRepository
                .findBySalonIdAndRolAndActivoTrueOrderByNombreAsc(salon.getId(), Rol.ESTILISTA);
        return publicoMapper.toCatalogo(salon, servicios, estilistas);
    }

    @Transactional(readOnly = true)
    public DisponibilidadResponse disponibilidad(String slug, Long servicioId, Long estilistaId,
                                                 LocalDate fecha) {
        Salon salon = salonPorSlug(slug);

        Servicio servicio = servicioRepository.findByIdAndSalonId(servicioId, salon.getId())
                .orElseThrow(() -> new NoEncontradoException("No se encontró el servicio"));
        if (!servicio.isActivo()) {
            throw new ReglaNegocioException("El servicio no está activo");
        }

        Usuario estilista = usuarioRepository
                .findByIdAndSalonIdAndRol(estilistaId, salon.getId(), Rol.ESTILISTA)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el estilista"));
        if (!estilista.isActivo()) {
            throw new ReglaNegocioException("El estilista no está activo");
        }
        if (!estilista.ofreceServicio(servicio.getId())) {
            throw new ReglaNegocioException("El estilista no ofrece el servicio");
        }

        LocalDateTime desde = fecha.atStartOfDay();
        LocalDateTime hasta = fecha.plusDays(1).atStartOfDay();
        List<Cita> citas = citaRepository
                .findBySalonIdAndEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        salon.getId(), estilista.getId(), ESTADOS_QUE_OCUPAN_AGENDA, desde, hasta);
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);

        List<LocalTime> horariosLibres = reglasAgenda.calcularHorariosLibres(
                salon.getConfiguracion(), fecha, servicio.getDuracionMinutos(), ahora, citas);

        return publicoMapper.toDisponibilidad(fecha, servicio, estilista, horariosLibres);
    }

    public CitaResponse reservar(String slug, CitaRequest request) {
        Salon salon = salonPorSlug(slug);
        return citaService.agendarEnLinea(salon.getId(), request);
    }

    private Salon salonPorSlug(String slug) {
        return salonRepository.findBySlug(slug)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));
    }
}
