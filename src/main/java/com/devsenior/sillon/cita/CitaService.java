package com.devsenior.sillon.cita;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cita.dto.CitaDTO;
import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.DatosRecordatorio;
import com.devsenior.sillon.cita.dto.DisponibilidadDTO;
import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteService;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@Service
public class CitaService {

    static final Set<EstadoCita> ESTADOS_QUE_OCUPAN_AGENDA = EnumSet.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);
    private static final Set<EstadoCita> DESTINOS_DEL_ESTILISTA = EnumSet.of(EstadoCita.COMPLETADA, EstadoCita.NO_ASISTIO);

    private final CitaRepository citaRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteService clienteService;
    private final ReglasAgenda reglasAgenda;
    private final CitaMapper citaMapper;
    private final Clock clock;

    public CitaService(CitaRepository citaRepository, SalonRepository salonRepository,
                       ServicioRepository servicioRepository, UsuarioRepository usuarioRepository,
                       ClienteService clienteService, ReglasAgenda reglasAgenda, CitaMapper citaMapper, Clock clock) {
        this.citaRepository = citaRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteService = clienteService;
        this.reglasAgenda = reglasAgenda;
        this.citaMapper = citaMapper;
        this.clock = clock;
    }

    /**
     * Cita creada por el salón: nace CONFIRMADA y con origen SALON.
     */
    @Transactional
    public CitaDTO agendarDesdeSalon(Long salonId, CitaRequest request) {
        return citaMapper.aDTO(agendar(salonId, request, EstadoCita.CONFIRMADA, OrigenCita.SALON));
    }

    /**
     * Reserva en línea del cliente final: usa el mismo método de agendar, nace PENDIENTE y con origen EN_LINEA.
     */
    @Transactional
    public CitaDTO reservarEnLinea(Long salonId, CitaRequest request) {
        return citaMapper.aDTO(agendar(salonId, request, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA));
    }

    /**
     * Trae las citas que ocupan agenda del estilista ese día y le pide a ReglasAgenda los horarios libres.
     */
    @Transactional(readOnly = true)
    public DisponibilidadDTO disponibilidad(Long salonId, Long servicioId, Long estilistaId, LocalDate fecha) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El salón no existe"));
        Servicio servicio = servicioRepository.findByIdAndSalonId(servicioId, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El servicio no existe"));
        if (!servicio.isActivo()) {
            throw new ReglaNegocioException("El servicio no está disponible");
        }
        Usuario estilista = buscarEstilista(salonId, estilistaId);
        if (!estilista.isActivo() || !estilista.ofrece(servicio.getId())) {
            throw new ReglaNegocioException(estilista.getNombre() + " no ofrece el servicio " + servicio.getNombre());
        }

        List<ReglasAgenda.Intervalo> ocupados = citaRepository
                .findByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThanOrderByInicioAsc(estilista.getId(),
                        ESTADOS_QUE_OCUPAN_AGENDA, fecha.plusDays(1).atStartOfDay(), fecha.atStartOfDay())
                .stream()
                .map(cita -> new ReglasAgenda.Intervalo(cita.getInicio(), cita.getFin()))
                .toList();
        List<LocalTime> libres = reglasAgenda.horariosLibres(salon.getConfiguracion(), fecha,
                servicio.getDuracionMinutos(), ocupados, LocalDateTime.now(clock));
        return new DisponibilidadDTO(fecha, servicio.getNombre(), estilista.getNombre(),
                servicio.getDuracionMinutos(), libres);
    }

    @Transactional(readOnly = true)
    public List<CitaDTO> listarDelDia(UsuarioPrincipal usuario, LocalDate fecha) {
        LocalDate dia = fecha != null ? fecha : LocalDate.now(clock);
        LocalDateTime desde = dia.atStartOfDay();
        LocalDateTime hasta = dia.plusDays(1).atStartOfDay();
        List<Cita> citas = usuario.esEstilista()
                ? citaRepository.findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        usuario.getSalonId(), usuario.getId(), desde, hasta)
                : citaRepository.findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        usuario.getSalonId(), desde, hasta);
        return citas.stream().map(citaMapper::aDTO).toList();
    }

    /**
     * Orden: la cita existe en el salón (404) → si es estilista, que sea suya (404) y que el destino sea
     * COMPLETADA o NO_ASISTIO (403) → la transición es válida (409).
     */
    @Transactional
    public CitaDTO cambiarEstado(UsuarioPrincipal usuario, Long citaId, EstadoCita destino) {
        Cita cita = buscarEnSalon(usuario.getSalonId(), citaId);
        if (usuario.esEstilista()) {
            if (!cita.getEstilista().getId().equals(usuario.getId())) {
                throw new RecursoNoEncontradoException("La cita no existe");
            }
            if (!DESTINOS_DEL_ESTILISTA.contains(destino)) {
                throw new AccionNoPermitidaException("Un estilista solo puede marcar sus citas como COMPLETADA o NO_ASISTIO");
            }
        }
        if (!cita.getEstado().puedeCambiarA(destino)) {
            throw new ReglaNegocioException("No se puede pasar una cita de " + cita.getEstado() + " a " + destino);
        }
        cita.setEstado(destino);
        cita.setFechaActualizacion(LocalDateTime.now(clock));
        return citaMapper.aDTO(citaRepository.saveAndFlush(cita));
    }

    /**
     * Datos verificados para el recordatorio, solo para citas PENDIENTE o CONFIRMADA (otra: 409).
     * Es de solo lectura: la llamada a la IA va fuera de esta transacción.
     */
    @Transactional(readOnly = true)
    public DatosRecordatorio datosRecordatorio(Long salonId, Long citaId) {
        Cita cita = buscarEnSalon(salonId, citaId);
        if (!cita.getEstado().ocupaAgenda()) {
            throw new ReglaNegocioException("Solo se generan recordatorios de citas PENDIENTE o CONFIRMADA; esta cita está "
                    + cita.getEstado());
        }
        return new DatosRecordatorio(cita.getId(), salonId, cita.getSalon().getNombre(), cita.getCliente().getNombre(),
                cita.getCliente().getTelefono(), FormatoRecordatorio.datos(cita));
    }

    /**
     * Único método de agendar, usado por la cita del salón y por la reserva en línea. El orden de las
     * validaciones es el de la SPEC; el cliente se busca o se crea solo cuando la cita pasó todas.
     */
    private Cita agendar(Long salonId, CitaRequest request, EstadoCita estadoInicial, OrigenCita origen) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El salón no existe"));

        Servicio servicio = servicioRepository.findByIdAndSalonId(request.servicioId(), salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El servicio no existe"));
        if (!servicio.isActivo()) {
            throw new ReglaNegocioException("El servicio no está disponible");
        }

        Usuario estilista = buscarEstilista(salonId, request.estilistaId());
        if (!estilista.isActivo()) {
            throw new ReglaNegocioException("El estilista no está activo");
        }
        if (!estilista.ofrece(servicio.getId())) {
            throw new ReglaNegocioException(estilista.getNombre() + " no ofrece el servicio " + servicio.getNombre());
        }

        LocalDateTime inicio = request.inicio();
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());
        if (inicio.isBefore(LocalDateTime.now(clock))) {
            throw new ReglaNegocioException("No se puede agendar una cita en el pasado");
        }
        reglasAgenda.validarHorario(salon.getConfiguracion(), inicio, fin);
        if (citaRepository.existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                estilista.getId(), ESTADOS_QUE_OCUPAN_AGENDA, fin, inicio)) {
            throw new ReglaNegocioException(estilista.getNombre() + " ya tiene una cita que se cruza con ese horario");
        }

        Cliente cliente = clienteService.buscarOCrear(salon, request.clienteNombre(), request.clienteTelefono());
        LocalDateTime ahora = LocalDateTime.now(clock);
        Cita cita = new Cita();
        cita.setSalon(salon);
        cita.setServicio(servicio);
        cita.setEstilista(estilista);
        cita.setCliente(cliente);
        cita.setInicio(inicio);
        cita.setFin(fin);
        cita.setPrecio(servicio.getPrecio());
        cita.setEstado(estadoInicial);
        cita.setOrigen(origen);
        cita.setNota(request.nota() == null || request.nota().isBlank() ? null : request.nota().trim());
        cita.setFechaCreacion(ahora);
        cita.setFechaActualizacion(ahora);
        return citaRepository.save(cita);
    }

    Usuario buscarEstilista(Long salonId, Long estilistaId) {
        return usuarioRepository.findByIdAndSalonIdAndRol(estilistaId, salonId, Rol.ESTILISTA)
                .orElseThrow(() -> new RecursoNoEncontradoException("El estilista no existe"));
    }

    Cita buscarEnSalon(Long salonId, Long citaId) {
        return citaRepository.findByIdAndSalonId(citaId, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La cita no existe"));
    }
}
