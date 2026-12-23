package com.devsenior.salon.publico.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.citas.model.Cita;
import com.devsenior.salon.citas.model.EstadoCita;
import com.devsenior.salon.citas.repository.CitaRepository;
import com.devsenior.salon.common.exeption.ResourceNotFoundException;
import com.devsenior.salon.publico.dto.CatalogoPublicoResponse;
import com.devsenior.salon.publico.dto.DisponibilidadResponse;
import com.devsenior.salon.publico.dto.EstilistaPublicoResponse;
import com.devsenior.salon.publico.dto.ServicioPublicoResponse;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.servicios.model.Servicio;
import com.devsenior.salon.servicios.repository.ServicioRepository;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

@Service
public class PublicoService {

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");

    private static final List<EstadoCita> ESTADOS_OCUPADOS =
            List.of(
                    EstadoCita.PENDIENTE,
                    EstadoCita.CONFIRMADA);

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final CitaRepository citaRepository;
    private final Clock clock;

    public PublicoService(
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            CitaRepository citaRepository,
            Clock clock) {

        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.citaRepository = citaRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CatalogoPublicoResponse obtenerCatalogo(
            String slug) {

        Salon salon = buscarSalon(slug);

        List<ServicioPublicoResponse> servicios =
                servicioRepository
                        .findAllBySalonIdAndActivoTrue(
                                salon.getId())
                        .stream()
                        .map(this::toServicioResponse)
                        .toList();

        List<EstilistaPublicoResponse> estilistas =
                usuarioRepository
                        .findAllBySalonIdAndRolAndActivoTrue(
                                salon.getId(),
                                RolUsuario.ESTILISTA)
                        .stream()
                        .map(this::toEstilistaResponse)
                        .toList();

        return new CatalogoPublicoResponse(
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                construirHorario(salon),
                servicios,
                estilistas);
    }

    @Transactional(readOnly = true)
    public DisponibilidadResponse obtenerDisponibilidad(
            String slug,
            Long servicioId,
            Long estilistaId,
            LocalDate fecha) {

        validarParametrosDisponibilidad(
                servicioId,
                estilistaId,
                fecha);

        Salon salon =
                buscarSalon(slug);

        Servicio servicio =
                servicioRepository
                        .findByIdAndSalonId(
                                servicioId,
                                salon.getId())
                        .filter(item ->
                                Boolean.TRUE.equals(
                                        item.getActivo()))
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Servicio no encontrado"));

        Usuario estilista =
                usuarioRepository
                        .findByIdAndSalonIdAndRolAndActivoTrue(
                                estilistaId,
                                salon.getId(),
                                RolUsuario.ESTILISTA)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Estilista no encontrado"));

        if (!estilista
                .getServicios()
                .contains(servicio)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El servicio no está asignado al estilista");
        }

        validarFechaDisponibilidad(
                salon,
                fecha);

        List<Cita> citasOcupadas =
                citaRepository
                        .findAllByEstilistaIdAndFechaAndEstadoIn(
                                estilista.getId(),
                                fecha,
                                ESTADOS_OCUPADOS);

        List<LocalTime> horariosLibres =
                calcularHorariosLibres(
                        salon,
                        servicio,
                        fecha,
                        citasOcupadas);

        return new DisponibilidadResponse(
                fecha,
                servicio.getNombre(),
                formarNombreCompleto(
                        estilista.getNombre(),
                        estilista.getApellido()),
                servicio.getDuracionMinutos(),
                horariosLibres);
    }

    private List<LocalTime> calcularHorariosLibres(
            Salon salon,
            Servicio servicio,
            LocalDate fecha,
            List<Cita> citasOcupadas) {

        List<LocalTime> horariosLibres =
                new ArrayList<>();

        LocalTime hora =
                salon.getHoraApertura();

        LocalTime cierre =
                salon.getHoraCierre();

        int intervalo =
                salon.getIntervaloAgendaMinutos();

        int duracion =
                servicio.getDuracionMinutos();

        LocalDate hoy =
                LocalDate.now(clock);

        LocalTime ahora =
                LocalTime.now(clock);

        while (!hora.isAfter(cierre)) {

            LocalTime horaCandidata =
                    hora;

            LocalTime fin =
                    horaCandidata.plusMinutes(
                            duracion);

            if (fin.isAfter(cierre)
                    || !fin.isAfter(horaCandidata)) {

                break;
            }

            boolean horarioPasado =
                    fecha.isEqual(hoy)
                            && !horaCandidata
                            .isAfter(ahora);

            boolean tieneCruce =
                    citasOcupadas
                            .stream()
                            .anyMatch(cita ->
                                    seCruzan(
                                            horaCandidata,
                                            fin,
                                            cita.getHoraInicio(),
                                            cita.getHoraFin()));

            if (!horarioPasado
                    && !tieneCruce) {

                horariosLibres.add(
                        horaCandidata);
            }

            hora = hora.plusMinutes(
                    intervalo);
        }

        return horariosLibres;
    }

    private boolean seCruzan(
            LocalTime inicioNuevo,
            LocalTime finNuevo,
            LocalTime inicioExistente,
            LocalTime finExistente) {

        return inicioNuevo.isBefore(finExistente)
                && finNuevo.isAfter(inicioExistente);
    }

    private void validarParametrosDisponibilidad(
            Long servicioId,
            Long estilistaId,
            LocalDate fecha) {

        if (servicioId == null
                || estilistaId == null
                || fecha == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "servicioId, estilistaId y fecha "
                            + "son obligatorios");
        }
    }

    private void validarFechaDisponibilidad(
            Salon salon,
            LocalDate fecha) {

        LocalDate hoy =
                LocalDate.now(clock);

        if (fecha.isBefore(hoy)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede consultar disponibilidad "
                            + "en fechas pasadas");
        }

        if (fecha.getDayOfWeek()
                == DayOfWeek.SUNDAY
                && !Boolean.TRUE.equals(
                salon.getAbreDomingos())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El salón está cerrado los domingos");
        }
    }

    private Salon buscarSalon(
            String slug) {

        if (slug == null
                || slug.isBlank()) {

            throw new ResourceNotFoundException(
                    "Salón no encontrado");
        }

        return salonRepository
                .findBySlug(slug.trim())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Salón no encontrado"));
    }

    private ServicioPublicoResponse toServicioResponse(
            Servicio servicio) {

        return new ServicioPublicoResponse(
                servicio.getId(),
                servicio.getNombre(),
                servicio.getDescripcion(),
                servicio.getDuracionMinutos(),
                servicio.getPrecio());
    }

    private EstilistaPublicoResponse toEstilistaResponse(
            Usuario estilista) {

        List<Long> servicioIds =
                estilista.getServicios()
                        .stream()
                        .filter(servicio ->
                                Boolean.TRUE.equals(
                                        servicio.getActivo()))
                        .map(Servicio::getId)
                        .toList();

        return new EstilistaPublicoResponse(
                estilista.getId(),
                formarNombreCompleto(
                        estilista.getNombre(),
                        estilista.getApellido()),
                servicioIds);
    }

    private String construirHorario(
            Salon salon) {

        String dias =
                Boolean.TRUE.equals(
                        salon.getAbreDomingos())
                        ? "Lunes a domingo"
                        : "Lunes a sábado "
                        + "(domingos cerrado)";

        return dias
                + ", de "
                + formatearHora(
                salon.getHoraApertura())
                + " a "
                + formatearHora(
                salon.getHoraCierre())
                + ".";
    }

    private String formatearHora(
            LocalTime hora) {

        if (hora == null) {

            throw new IllegalStateException(
                    "El salón no tiene el horario configurado");
        }

        return hora.format(FORMATO_HORA);
    }

    private String formarNombreCompleto(
            String nombre,
            String apellido) {

        if (apellido == null
                || apellido.isBlank()) {

            return nombre;
        }

        return nombre + " " + apellido;
    }
}