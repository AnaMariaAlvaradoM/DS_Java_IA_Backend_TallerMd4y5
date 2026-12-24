package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;
import com.devsenior.sillon.cita.dto.DatosCitaVerificada;
import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteService;
import com.devsenior.sillon.compartido.excepcion.AccesoDenegadoException;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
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
 * Casos de uso para agendar, consultar por día y transicionar estados de las citas del salón.
 */
@Service
public class CitaService {

    private static final List<EstadoCita> ESTADOS_OCUPAN_AGENDA = List.of(
            EstadoCita.PENDIENTE,
            EstadoCita.CONFIRMADA
    );

    private final CitaRepository citaRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final ClienteService clienteService;
    private final ReglasAgenda reglasAgenda;
    private final CitaMapper citaMapper;
    private final Clock clock;

    public CitaService(
            CitaRepository citaRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            SalonRepository salonRepository,
            ClienteService clienteService,
            ReglasAgenda reglasAgenda,
            CitaMapper citaMapper,
            Clock clock
    ) {
        this.citaRepository = citaRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.clienteService = clienteService;
        this.reglasAgenda = reglasAgenda;
        this.citaMapper = citaMapper;
        this.clock = clock;
    }

    @Transactional
    public CitaResponse agendarDesdeSalon(Long salonId, CitaRequest request) {
        return agendarInterno(salonId, request, EstadoCita.CONFIRMADA, OrigenCita.SALON);
    }

    /**
     * Flujo único de agendamiento compartido por citas del salón y reservas en línea.
     */
    @Transactional
    public CitaResponse agendarInterno(
            Long salonId,
            CitaRequest request,
            EstadoCita estadoInicial,
            OrigenCita origen
    ) {
        // 1. Servicio existente en el salón y activo
        Servicio servicio = servicioRepository.findByIdAndSalonId(request.servicioId(), salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado"));
        if (!servicio.isActivo()) {
            throw new ConflictoException("El servicio seleccionado no está activo");
        }

        // 2. Estilista existente en el salón, con rol ESTILISTA, activo y que ofrece el servicio
        Usuario estilista = usuarioRepository.findByIdAndSalonIdAndRol(
                request.estilistaId(),
                salonId,
                Rol.ESTILISTA
        ).orElseThrow(() -> new RecursoNoEncontradoException("Estilista no encontrado"));
        if (!estilista.isActivo()) {
            throw new ConflictoException("El estilista seleccionado no está activo");
        }
        if (!estilista.ofreceServicio(servicio.getId())) {
            throw new ConflictoException("El estilista no ofrece el servicio seleccionado");
        }

        // 3. Cálculo exacto de fin
        LocalDateTime inicio = request.inicio().truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());

        // 4. La cita no puede estar en el pasado según el reloj del negocio
        LocalDateTime ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        if (inicio.isBefore(ahora)) {
            throw new ConflictoException("No se puede agendar una cita en el pasado");
        }

        // 5. Validación del horario del salón
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
        reglasAgenda.validarHorario(salon.getConfiguracion(), inicio, fin);

        // 6. Sin cruce con otras citas que ocupan agenda del estilista
        List<Cita> cruces = citaRepository.findCitasQueSeCruzan(
                salonId,
                estilista.getId(),
                ESTADOS_OCUPAN_AGENDA,
                inicio,
                fin
        );
        if (!cruces.isEmpty()) {
            throw new ConflictoException("El estilista ya tiene una cita en ese horario");
        }

        // 7. Buscar o crear cliente, congelar precio y persistir cita
        Cliente cliente = clienteService.buscarOCrear(salon, request.clienteNombre(), request.clienteTelefono());

        Cita cita = new Cita();
        cita.setInicio(inicio);
        cita.setFin(fin);
        cita.setPrecio(servicio.getPrecio());
        cita.setEstado(estadoInicial);
        cita.setOrigen(origen);
        cita.setNota(request.nota() != null ? request.nota().trim() : null);
        cita.setFechaCreacion(ahora);
        cita.setFechaActualizacion(ahora);
        cita.setSalon(salon);
        cita.setCliente(cliente);
        cita.setEstilista(estilista);
        cita.setServicio(servicio);

        Cita guardada = citaRepository.save(cita);
        return citaMapper.aRespuesta(guardada);
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listarPorDia(UsuarioPrincipal principal, LocalDate fechaOpcional) {
        LocalDate fecha = fechaOpcional != null ? fechaOpcional : LocalDate.now(clock);
        LocalDateTime desde = fecha.atStartOfDay();
        LocalDateTime hasta = fecha.atTime(LocalTime.MAX);

        List<Cita> citas = principal.getRol() == Rol.ESTILISTA
                ? citaRepository.findBySalonIdAndEstilistaIdAndInicioBetweenOrderByInicioAsc(
                        principal.getSalonId(),
                        principal.getId(),
                        desde,
                        hasta
                )
                : citaRepository.findBySalonIdAndInicioBetweenOrderByInicioAsc(
                        principal.getSalonId(),
                        desde,
                        hasta
                );

        return citas.stream()
                .map(citaMapper::aRespuesta)
                .toList();
    }

    @Transactional
    public CitaResponse cambiarEstado(UsuarioPrincipal principal, Long citaId, EstadoCita nuevoEstado) {
        Cita cita = citaRepository.findByIdAndSalonId(citaId, principal.getSalonId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));

        if (principal.getRol() == Rol.ESTILISTA) {
            if (!cita.getEstilista().getId().equals(principal.getId())) {
                throw new RecursoNoEncontradoException("Cita no encontrada");
            }
            if (nuevoEstado != EstadoCita.COMPLETADA && nuevoEstado != EstadoCita.NO_ASISTIO) {
                throw new AccesoDenegadoException("Un estilista solo puede marcar sus citas como COMPLETADA o NO_ASISTIO");
            }
        }

        if (!cita.getEstado().puedeTransicionarA(nuevoEstado)) {
            throw new ConflictoException(
                    "No se puede pasar una cita de " + cita.getEstado() + " a " + nuevoEstado
            );
        }

        cita.setEstado(nuevoEstado);
        LocalDateTime ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime fechaActualizacion = cita.getFechaCreacion() != null && !ahora.isAfter(cita.getFechaCreacion())
                ? cita.getFechaCreacion().plusSeconds(1)
                : ahora;
        cita.setFechaActualizacion(fechaActualizacion);
        Cita actualizada = citaRepository.saveAndFlush(cita);
        return citaMapper.aRespuesta(actualizada);
    }

    @Transactional(readOnly = true)
    public DatosCitaVerificada obtenerCitaParaRecordatorio(Long salonId, Long citaId) {
        Cita cita = citaRepository.findByIdAndSalonId(citaId, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));

        if (cita.getEstado() != EstadoCita.PENDIENTE && cita.getEstado() != EstadoCita.CONFIRMADA) {
            throw new ConflictoException(
                    "Solo se pueden generar recordatorios para citas pendientes o confirmadas"
            );
        }

        return new DatosCitaVerificada(
                cita.getId(),
                cita.getSalon().getNombre(),
                cita.getSalon().getDireccion(),
                cita.getSalon().getCiudad(),
                cita.getCliente().getNombre(),
                cita.getCliente().getTelefono(),
                cita.getServicio().getNombre(),
                cita.getServicio().getDuracionMinutos(),
                cita.getEstilista().getNombre(),
                cita.getInicio(),
                cita.getPrecio()
        );
    }
}
