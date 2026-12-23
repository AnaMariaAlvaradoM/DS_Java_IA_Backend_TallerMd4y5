package com.devsenior.sillon.publico.service;

import com.devsenior.sillon.cita.model.Cita;
import com.devsenior.sillon.cita.model.EstadoCita;
import com.devsenior.sillon.cita.repository.CitaRepository;
import com.devsenior.sillon.cita.service.ReglasAgenda;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.publico.dto.RespuestaDisponibilidad;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.servicio.repository.ServicioRepository;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

/**
 * Calcula la disponibilidad pública de un estilista para un servicio y fecha dados.
 */
@Service
@Transactional(readOnly = true)
public class DisponibilidadService {

    private static final List<EstadoCita> ESTADOS_OCUPAN_AGENDA = Arrays.stream(EstadoCita.values())
            .filter(EstadoCita::ocupaAgenda)
            .toList();

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final CitaRepository citaRepository;
    private final ReglasAgenda reglasAgenda;
    private final Clock reloj;

    public DisponibilidadService(
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            CitaRepository citaRepository,
            ReglasAgenda reglasAgenda,
            Clock reloj
    ) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.citaRepository = citaRepository;
        this.reglasAgenda = reglasAgenda;
        this.reloj = reloj;
    }

    /**
     * Consulta los horarios libres del estilista en el salón para la fecha y servicio indicados.
     */
    public RespuestaDisponibilidad consultar(String slug, Long servicioId, Long estilistaId, LocalDate fecha) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado."));

        Servicio servicio = servicioRepository.findByIdAndSalonId(servicioId, salon.getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado."));
        if (!servicio.isActivo()) {
            throw new ReglaDeNegocioException("El servicio no está activo.");
        }

        Usuario estilista = usuarioRepository.findByIdAndSalonIdAndRol(estilistaId, salon.getId(), Rol.ESTILISTA)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estilista no encontrado."));
        if (!estilista.isActivo()) {
            throw new ReglaDeNegocioException("El estilista no está activo.");
        }
        if (!estilista.ofreceServicio(servicio.getId())) {
            throw new ReglaDeNegocioException("El estilista no ofrece el servicio seleccionado.");
        }

        LocalDateTime inicioDia = fecha.atStartOfDay();
        LocalDateTime inicioDiaSiguiente = fecha.plusDays(1).atStartOfDay();
        List<Cita> citasOcupadas = citaRepository
                .findBySalonIdAndEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        salon.getId(),
                        estilista.getId(),
                        ESTADOS_OCUPAN_AGENDA,
                        inicioDia,
                        inicioDiaSiguiente
                );

        List<LocalTime> horariosLibres = reglasAgenda.calcularHorariosLibres(
                fecha,
                servicio.getDuracionMinutos(),
                salon.getConfiguracion(),
                citasOcupadas,
                LocalDateTime.now(reloj)
        );

        return new RespuestaDisponibilidad(
                fecha,
                servicio.getNombre(),
                estilista.getNombre(),
                servicio.getDuracionMinutos(),
                horariosLibres
        );
    }
}
