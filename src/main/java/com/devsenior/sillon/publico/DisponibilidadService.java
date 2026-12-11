package com.devsenior.sillon.publico;

import com.devsenior.sillon.cita.Cita;
import com.devsenior.sillon.cita.CitaRepository;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.ReglasAgenda;

import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepciones.ReglaNegocioException;

import com.devsenior.sillon.publico.dto.DisponibilidadResponse;

import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DisponibilidadService {

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final CitaRepository citaRepository;
    private final ReglasAgenda reglasAgenda;

    private static final List<EstadoCita> ESTADOS_OCUPADOS =
            List.of(
                    EstadoCita.PENDIENTE,
                    EstadoCita.CONFIRMADA
            );

    public DisponibilidadService(
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            CitaRepository citaRepository,
            ReglasAgenda reglasAgenda) {

        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.citaRepository = citaRepository;
        this.reglasAgenda = reglasAgenda;
    }

    public DisponibilidadResponse obtenerDisponibilidad(
            String slug,
            Long servicioId,
            Long estilistaId,
            LocalDate fecha) {

        // 1. Buscar salón por slug

        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón no encontrado"));

        Long salonId = salon.getId();

        // 2. Buscar y validar servicio

        Servicio servicio = servicioRepository
                .findByIdAndSalonId(servicioId, salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Servicio no encontrado"));

        if (!servicio.isActivo()) {
            throw new ReglaNegocioException(
                    "El servicio no está activo");
        }

        // 3. Buscar y validar estilista

        Usuario estilista = usuarioRepository
                .findUsuarioByIdAndSalonIdAndRol(
                        estilistaId,
                        salonId,
                        Rol.ESTILISTA
                )
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Estilista no encontrado"));

        if (!estilista.isActivo()) {
            throw new ReglaNegocioException(
                    "El estilista no está activo");
        }

        if (!estilista.ofreceServicio(servicio.getId())) {
            throw new ReglaNegocioException(
                    "El estilista no ofrece este servicio");
        }

        // 4. Determinar intervalo del día consultado

        LocalDateTime desde = fecha.atStartOfDay();

        LocalDateTime hasta = fecha.plusDays(1)
                .atStartOfDay();

        // 5. Consultar citas que ocupan agenda

        List<Cita> citas = citaRepository
                .findBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        salonId,
                        estilista.getId(),
                        ESTADOS_OCUPADOS,
                        hasta,
                        desde
                );

        // 6. Calcular horarios libres

        List<LocalTime> horariosLibres =
                reglasAgenda.calcularHorariosLibres(
                        salon.getConfiguracion(),
                        fecha,
                        servicio.getDuracionMinutos(),
                        citas
                );

        // 7. Construir respuesta pública

        return new DisponibilidadResponse(
                fecha,
                servicio.getNombre(),
                estilista.getNombre(),
                servicio.getDuracionMinutos(),
                horariosLibres
        );
    }
}