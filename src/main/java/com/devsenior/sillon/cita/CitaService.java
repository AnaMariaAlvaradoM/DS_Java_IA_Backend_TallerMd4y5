package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;
import com.devsenior.sillon.cita.dto.DatosRecordatorio;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteService;

import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;
import com.devsenior.sillon.usuario.Rol;

import com.devsenior.sillon.compartido.excepciones
        .RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepciones
        .ReglaNegocioException;
import com.devsenior.sillon.compartido.excepciones
        .AccionNoPermitidaException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

@Service
public class CitaService {

    private final CitaRepository citaRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteService clienteService;
    private final ReglasAgenda reglasAgenda;
    private final CitaMapper citaMapper;
    private final Clock clock;

    private static final List<EstadoCita> ESTADOS_OCUPADOS =
            List.of(
                    EstadoCita.PENDIENTE,
                    EstadoCita.CONFIRMADA
            );

    private static final Locale LOCALE_COLOMBIA =
            Locale.forLanguageTag("es-CO");

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern(
                    "EEEE d 'de' MMMM",
                    LOCALE_COLOMBIA
            );

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern(
                    "h:mm a",
                    LOCALE_COLOMBIA
            );

    public CitaService(
            CitaRepository citaRepository,
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            ClienteService clienteService,
            ReglasAgenda reglasAgenda,
            CitaMapper citaMapper,
            Clock clock) {

        this.citaRepository = citaRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteService = clienteService;
        this.reglasAgenda = reglasAgenda;
        this.citaMapper = citaMapper;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CitaResponse crearCita(
            Long salonId, CitaRequest request) {

        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón no encontrado"));

        return agendar(salon, request, OrigenCita.SALON);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CitaResponse crearReserva(
            String slug, CitaRequest request) {

        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón no encontrado"));

        return agendar(salon, request, OrigenCita.EN_LINEA);
    }

    private CitaResponse agendar(
            Salon salon,
            CitaRequest request,
            OrigenCita origen) {

        Long salonId = salon.getId();

        // 1. Validar servicio

        Servicio servicio = servicioRepository
                .findByIdAndSalonId(
                        request.servicioId(), salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Servicio no encontrado"));

        if (!servicio.isActivo()) {
            throw new ReglaNegocioException(
                    "El servicio no está activo");
        }

        // 2. Validar estilista

        Usuario estilista = usuarioRepository
                .findByIdAndSalonIdAndRol(
                        request.estilistaId(),
                        salonId,
                        Rol.ESTILISTA)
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

        // 3. Calcular inicio y fin

        LocalDateTime inicio = request.inicio();

        LocalDateTime fin = inicio.plusMinutes(
                servicio.getDuracionMinutos());

        // 4. Validar que no esté en el pasado

        if (inicio.isBefore(LocalDateTime.now(clock))) {
            throw new ReglaNegocioException(
                    "No se puede agendar una cita en el pasado");
        }

        // 5. Validar horario del salón

        reglasAgenda.validarHorario(
                salon.getConfiguracion(),
                inicio,
                fin
        );

        // 6. Validar cruces

        boolean hayCruce = citaRepository
                .existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        salonId,
                        estilista.getId(),
                        ESTADOS_OCUPADOS,
                        fin,
                        inicio
                );

        if (hayCruce) {
            throw new ReglaNegocioException(
                    "El estilista tiene otra cita en ese horario");
        }

        // 7. Buscar o crear cliente

        Cliente cliente = clienteService.buscarOCrear(
                request.clienteNombre(),
                request.clienteTelefono(),
                salon
        );

        // Determinar estado inicial

        EstadoCita estado = origen == OrigenCita.SALON
                ? EstadoCita.CONFIRMADA
                : EstadoCita.PENDIENTE;

        // Crear cita

        Cita cita = new Cita(
                inicio,
                fin,
                servicio.getPrecio(),
                estado,
                origen,
                request.nota(),
                salon,
                cliente,
                estilista,
                servicio,
                LocalDateTime.now(clock)
        );

        // Guardar y retornar

        return citaMapper.toResponse(
                citaRepository.saveAndFlush(cita));
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listarCitas(
            Long salonId,
            Long usuarioId,
            Rol rol,
            LocalDate fecha) {

        LocalDate dia = fecha == null
                ? LocalDate.now(clock)
                : fecha;

        LocalDateTime desde = dia.atStartOfDay();

        LocalDateTime hasta = dia.plusDays(1)
                .atStartOfDay();

        List<Cita> citas;

        if (rol == Rol.DUENO) {

            citas = citaRepository
                    .findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                            salonId,
                            desde,
                            hasta
                    );

        } else if (rol == Rol.ESTILISTA) {

            citas = citaRepository
                    .findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                            salonId,
                            usuarioId,
                            desde,
                            hasta
                    );

        } else {

            throw new AccionNoPermitidaException(
                    "No tienes permiso para consultar la agenda");
        }

        return citas.stream()
                .map(citaMapper::toResponse)
                .toList();
    }

    @Transactional
    public CitaResponse cambiarEstado(
            Long salonId,
            Long usuarioId,
            Rol rol,
            Long citaId,
            EstadoCita nuevoEstado) {

        // 1. Buscar cita dentro del salón

        Cita cita = citaRepository
                .findCitaByIdAndSalonId(citaId, salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Cita no encontrada"));

        // 2. Validar permisos del estilista

        if (rol == Rol.ESTILISTA) {

            if (!cita.getEstilista().getId().equals(usuarioId)) {

                throw new RecursoNoEncontradoException(
                        "Cita no encontrada");
            }

            if (nuevoEstado != EstadoCita.COMPLETADA
                    && nuevoEstado != EstadoCita.NO_ASISTIO) {

                throw new AccionNoPermitidaException(
                        "El estilista solo puede completar "
                                + "citas o marcarlas como no asistidas");
            }

        } else if (rol != Rol.DUENO) {

            throw new AccionNoPermitidaException(
                    "No tienes permiso para modificar citas");
        }

        // 3. Validar transición

        if (!cita.getEstado().puedeCambiarA(nuevoEstado)) {

            throw new ReglaNegocioException(
                    "No se permite cambiar el estado de "
                            + cita.getEstado()
                            + " a "
                            + nuevoEstado);
        }

        // 4. Actualizar cita

        cita.setEstado(nuevoEstado);

        cita.setFechaActualizacion(
                LocalDateTime.now(clock));

        // 5. Guardar y retornar

        return citaMapper.toResponse(
                citaRepository.saveAndFlush(cita));
    }

    // Preparar datos verificados para el recordatorio con IA

    @Transactional(readOnly = true)
    public DatosRecordatorio obtenerDatosRecordatorio(
            Long salonId,
            Long citaId) {

        // 1. Buscar cita dentro del salón

        Cita cita = citaRepository
                .findByIdAndSalonId(citaId, salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Cita no encontrada"));

        // 2. Validar estado de la cita

        if (!ESTADOS_OCUPADOS.contains(cita.getEstado())) {

            throw new ReglaNegocioException(
                    "Solo se pueden generar recordatorios "
                            + "para citas pendientes o confirmadas");
        }

        // 3. Obtener entidades relacionadas

        Salon salon = cita.getSalon();
        Cliente cliente = cita.getCliente();
        Servicio servicio = cita.getServicio();
        Usuario estilista = cita.getEstilista();

        // 4. Obtener duración registrada de la cita

        long duracion = Duration.between(
                cita.getInicio(),
                cita.getFin()
        ).toMinutes();

        // 5. Formatear fecha y hora

        String fecha = cita.getInicio()
                .format(FORMATO_FECHA);

        String hora = cita.getInicio()
                .format(FORMATO_HORA)
                .replace('\u00A0', ' ')
                .replace('\u202F', ' ');

        // 6. Formatear precio registrado de la cita

        String valor = "$" + NumberFormat
                .getIntegerInstance(LOCALE_COLOMBIA)
                .format(cita.getPrecio());

        // 7. Construir dirección completa

        String direccion = salon.getDireccion()
                + ", " + salon.getCiudad();

        // 8. Construir datos verificados

        String datos = """
                Servicio: %s (%d minutos)
                Estilista: %s
                Fecha: %s
                Hora: %s
                Valor: %s
                Dirección: %s
                """.formatted(
                servicio.getNombre(),
                duracion,
                estilista.getNombre(),
                fecha,
                hora,
                valor,
                direccion
        ).strip();

        // 9. Retornar DTO interno

        return new DatosRecordatorio(
                cita.getId(),
                salon.getNombre(),
                cliente.getNombre(),
                cliente.getTelefono(),
                datos
        );
    }
}