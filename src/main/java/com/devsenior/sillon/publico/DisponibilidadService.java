package com.devsenior.sillon.publico;

import com.devsenior.sillon.cita.Cita;
import com.devsenior.sillon.cita.CitaRepository;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.ReglasAgenda;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.publico.dto.DisponibilidadResponse;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso público para consultar horarios disponibles reales de un estilista y servicio.
 */
@Service
public class DisponibilidadService {

    private static final List<EstadoCita> ESTADOS_OCUPAN_AGENDA = List.of(
            EstadoCita.PENDIENTE,
            EstadoCita.CONFIRMADA
    );

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final CitaRepository citaRepository;
    private final ReglasAgenda reglasAgenda;
    private final Clock clock;

    public DisponibilidadService(
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            CitaRepository citaRepository,
            ReglasAgenda reglasAgenda,
            Clock clock
    ) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.citaRepository = citaRepository;
        this.reglasAgenda = reglasAgenda;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DisponibilidadResponse consultarDisponibilidad(
            String slug,
            Long servicioId,
            Long estilistaId,
            LocalDate fecha
    ) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        Servicio servicio = servicioRepository.findByIdAndSalonId(servicioId, salon.getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado"));
        if (!servicio.isActivo()) {
            throw new ConflictoException("El servicio seleccionado no está activo");
        }

        Usuario estilista = usuarioRepository.findByIdAndSalonIdAndRol(
                estilistaId,
                salon.getId(),
                Rol.ESTILISTA
        ).orElseThrow(() -> new RecursoNoEncontradoException("Estilista no encontrado"));
        if (!estilista.isActivo()) {
            throw new ConflictoException("El estilista seleccionado no está activo");
        }
        if (!estilista.ofreceServicio(servicioId)) {
            throw new ConflictoException("El estilista no ofrece el servicio seleccionado");
        }

        LocalDateTime desde = fecha.atStartOfDay();
        LocalDateTime hasta = fecha.atTime(LocalTime.MAX);
        List<Cita> citasOcupadas = citaRepository
                .findBySalonIdAndEstilistaIdAndEstadoInAndInicioBetweenOrderByInicioAsc(
                        salon.getId(),
                        estilistaId,
                        ESTADOS_OCUPAN_AGENDA,
                        desde,
                        hasta
                );

        LocalDateTime ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        List<LocalTime> horariosLibres = reglasAgenda.calcularHorariosLibres(
                salon.getConfiguracion(),
                fecha,
                servicio.getDuracionMinutos(),
                citasOcupadas,
                ahora
        );

        return new DisponibilidadResponse(
                fecha,
                servicio.getNombre(),
                estilista.getNombre(),
                servicio.getDuracionMinutos(),
                horariosLibres
        );
    }
}
