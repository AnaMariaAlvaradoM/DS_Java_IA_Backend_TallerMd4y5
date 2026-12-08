package com.devsenior.sillon.cita;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteService;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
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
public class CitaService {

    private static final List<EstadoCita> ESTADOS_QUE_OCUPAN_AGENDA =
            List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);

    private final CitaRepository citaRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteService clienteService;
    private final ReglasAgenda reglasAgenda;
    private final CitaMapper citaMapper;
    private final Clock reloj;

    public CitaService(CitaRepository citaRepository,
                       SalonRepository salonRepository,
                       ServicioRepository servicioRepository,
                       UsuarioRepository usuarioRepository,
                       ClienteService clienteService,
                       ReglasAgenda reglasAgenda,
                       CitaMapper citaMapper,
                       Clock reloj) {
        this.citaRepository = citaRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteService = clienteService;
        this.reglasAgenda = reglasAgenda;
        this.citaMapper = citaMapper;
        this.reloj = reloj;
    }

    @Transactional
    public CitaResponse agendarSalon(Long salonId, CitaRequest request) {
        return agendar(salonId, request, EstadoCita.CONFIRMADA, OrigenCita.SALON);
    }

    @Transactional
    public CitaResponse agendarEnLinea(Long salonId, CitaRequest request) {
        return agendar(salonId, request, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA);
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listar(Long salonId, Long usuarioId, Rol rol, LocalDate fecha) {
        LocalDate dia = fecha != null ? fecha : LocalDate.now(reloj);
        LocalDateTime desde = dia.atStartOfDay();
        LocalDateTime hasta = dia.plusDays(1).atStartOfDay();

        List<Cita> citas = Rol.ESTILISTA.equals(rol)
                ? citaRepository
                        .findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                                salonId, usuarioId, desde, hasta)
                : citaRepository
                        .findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                                salonId, desde, hasta);

        return citas.stream().map(citaMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DatosRecordatorio datosRecordatorio(Long salonId, Long citaId) {
        Cita cita = citaRepository.findByIdAndSalonId(citaId, salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró la cita"));

        if (!cita.getEstado().ocupaAgenda()) {
            throw new ReglaNegocioException(
                    "Solo se puede generar el recordatorio de una cita pendiente o confirmada");
        }

        return citaMapper.toDatosRecordatorio(cita);
    }

    @Transactional
    public CitaResponse cambiarEstado(Long salonId, Long usuarioId, Rol rol, Long citaId,
                                      EstadoCitaRequest request) {
        Cita cita = citaRepository.findByIdAndSalonId(citaId, salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró la cita"));

        if (Rol.ESTILISTA.equals(rol)) {
            if (!cita.getEstilista().getId().equals(usuarioId)) {
                throw new NoEncontradoException("No se encontró la cita");
            }
            if (request.estado() != EstadoCita.COMPLETADA && request.estado() != EstadoCita.NO_ASISTIO) {
                throw new AccionNoPermitidaException(
                        "El estilista solo puede marcar la cita como COMPLETADA o NO_ASISTIO");
            }
        }

        if (!cita.getEstado().puedeCambiarA(request.estado())) {
            throw new ReglaNegocioException("No se puede cambiar la cita de "
                    + cita.getEstado() + " a " + request.estado());
        }

        cita.setEstado(request.estado());
        cita.setFechaActualizacion(ahoraPosterior(cita.getFechaCreacion()));
        citaRepository.saveAndFlush(cita);
        return citaMapper.toResponse(cita);
    }

    private CitaResponse agendar(Long salonId, CitaRequest request, EstadoCita estado, OrigenCita origen) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));

        Servicio servicio = servicioRepository.findByIdAndSalonId(request.servicioId(), salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el servicio"));
        if (!servicio.isActivo()) {
            throw new ReglaNegocioException("El servicio no está activo");
        }

        Usuario estilista = usuarioRepository
                .findByIdAndSalonIdAndRol(request.estilistaId(), salonId, Rol.ESTILISTA)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el estilista"));
        if (!estilista.isActivo()) {
            throw new ReglaNegocioException("El estilista no está activo");
        }
        if (!estilista.ofreceServicio(servicio.getId())) {
            throw new ReglaNegocioException("El estilista no ofrece el servicio");
        }

        LocalDateTime inicio = request.inicio().truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);

        if (inicio.isBefore(ahora)) {
            throw new ReglaNegocioException("No se puede agendar una cita en el pasado");
        }
        reglasAgenda.validarHorario(salon.getConfiguracion(), inicio, fin);

        boolean cruce = citaRepository
                .existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                        salonId, estilista.getId(), ESTADOS_QUE_OCUPAN_AGENDA, fin, inicio);
        if (cruce) {
            throw new ReglaNegocioException("El estilista ya tiene una cita en ese horario");
        }

        Cliente cliente = clienteService.buscarOCrear(salonId, request.clienteNombre(),
                request.clienteTelefono());
        Cita cita = new Cita(salon, servicio, estilista, cliente, inicio, fin, servicio.getPrecio(),
                estado, origen, normalizarNota(request.nota()), ahora, ahora);
        citaRepository.saveAndFlush(cita);
        return citaMapper.toResponse(cita);
    }

    private LocalDateTime ahoraPosterior(LocalDateTime referencia) {
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        return ahora.isAfter(referencia) ? ahora : referencia.plusSeconds(1);
    }

    private String normalizarNota(String nota) {
        if (nota == null || nota.isBlank()) {
            return null;
        }
        return nota.trim();
    }
}
