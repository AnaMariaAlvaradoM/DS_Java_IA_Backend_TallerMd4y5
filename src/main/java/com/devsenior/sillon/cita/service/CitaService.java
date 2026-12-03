package com.devsenior.sillon.cita.service;

import com.devsenior.sillon.cita.dto.RespuestaCita;
import com.devsenior.sillon.cita.dto.SolicitudCita;
import com.devsenior.sillon.cita.mapper.CitaMapper;
import com.devsenior.sillon.cita.model.Cita;
import com.devsenior.sillon.cita.model.EstadoCita;
import com.devsenior.sillon.cita.model.OrigenCita;
import com.devsenior.sillon.cita.repository.CitaRepository;
import com.devsenior.sillon.cliente.model.Cliente;
import com.devsenior.sillon.cliente.service.ClienteService;
import com.devsenior.sillon.compartido.excepcion.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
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
import java.util.Arrays;
import java.util.List;

@Service
public class CitaService {

    private static final List<EstadoCita> ESTADOS_OCUPAN_AGENDA = Arrays.stream(EstadoCita.values())
            .filter(EstadoCita::ocupaAgenda)
            .toList();

    private final CitaRepository citaRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteService clienteService;
    private final ReglasAgenda reglasAgenda;
    private final CitaMapper citaMapper;
    private final Clock reloj;

    public CitaService(
            CitaRepository citaRepository,
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            ClienteService clienteService,
            ReglasAgenda reglasAgenda,
            CitaMapper citaMapper,
            Clock reloj
    ) {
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
    public RespuestaCita crearCitaSalon(Long salonId, SolicitudCita solicitud) {
        Salon salon = buscarSalonPorId(salonId);
        return agendar(salon, solicitud, EstadoCita.CONFIRMADA, OrigenCita.SALON);
    }

    @Transactional
    public RespuestaCita reservarEnLinea(Long salonId, SolicitudCita solicitud) {
        Salon salon = buscarSalonPorId(salonId);
        return agendar(salon, solicitud, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA);
    }

    @Transactional
    public RespuestaCita reservarEnLineaPorSlug(String slug, SolicitudCita solicitud) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado."));
        return agendar(salon, solicitud, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA);
    }

    @Transactional(readOnly = true)
    public List<RespuestaCita> listarPorDia(Long salonId, Long usuarioId, Rol rol, LocalDate fecha) {
        if (salonId == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        LocalDate fechaConsulta = fecha != null ? fecha : LocalDate.now(reloj);
        LocalDateTime inicioDia = fechaConsulta.atStartOfDay();
        LocalDateTime inicioDiaSiguiente = fechaConsulta.plusDays(1).atStartOfDay();

        List<Cita> citas = rol == Rol.ESTILISTA
                ? citaRepository.findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        salonId, usuarioId, inicioDia, inicioDiaSiguiente)
                : citaRepository.findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                        salonId, inicioDia, inicioDiaSiguiente);

        return citas.stream()
                .map(citaMapper::aRespuesta)
                .toList();
    }

    @Transactional
    public RespuestaCita cambiarEstado(
            Long salonId,
            Long citaId,
            Long usuarioId,
            Rol rol,
            EstadoCita nuevoEstado
    ) {
        if (salonId == null || citaId == null) {
            throw new RecursoNoEncontradoException("Cita no encontrada.");
        }

        Cita cita = citaRepository.findByIdAndSalonId(citaId, salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada."));

        if (rol == Rol.ESTILISTA) {
            if (!cita.getEstilista().getId().equals(usuarioId)) {
                throw new RecursoNoEncontradoException("Cita no encontrada.");
            }
            if (nuevoEstado != EstadoCita.COMPLETADA && nuevoEstado != EstadoCita.NO_ASISTIO) {
                throw new AccionNoPermitidaException(
                        "Un estilista solo puede marcar la cita como COMPLETADA o NO_ASISTIO.");
            }
        }

        if (!cita.getEstado().puedeCambiarA(nuevoEstado)) {
            throw new ReglaDeNegocioException(
                    "No se puede cambiar el estado de " + cita.getEstado() + " a " + nuevoEstado + ".");
        }

        cita.setEstado(nuevoEstado);
        Cita actualizada = citaRepository.saveAndFlush(cita);
        return citaMapper.aRespuesta(actualizada);
    }

    private RespuestaCita agendar(
            Salon salon,
            SolicitudCita solicitud,
            EstadoCita estadoInicial,
            OrigenCita origen
    ) {
        // 1. El servicio existe en el salón y está activo.
        Servicio servicio = servicioRepository.findByIdAndSalonId(solicitud.servicioId(), salon.getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado."));
        if (!servicio.isActivo()) {
            throw new ReglaDeNegocioException("El servicio no está activo.");
        }

        // 2. El estilista existe en el salón, está activo y ofrece ese servicio.
        Usuario estilista = usuarioRepository.findByIdAndSalonIdAndRol(
                        solicitud.estilistaId(), salon.getId(), Rol.ESTILISTA)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estilista no encontrado."));
        if (!estilista.isActivo()) {
            throw new ReglaDeNegocioException("El estilista no está activo.");
        }
        if (!estilista.ofreceServicio(servicio.getId())) {
            throw new ReglaDeNegocioException("El estilista no ofrece el servicio seleccionado.");
        }

        // 3. Se calcula el fin con la duración del servicio.
        LocalDateTime inicio = solicitud.inicio();
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());

        // 4. La cita no está en el pasado (con el reloj del proyecto).
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (inicio.isBefore(ahora)) {
            throw new ReglaDeNegocioException("No se puede agendar una cita en el pasado.");
        }

        // 5. Cumple el horario del salón.
        ConfiguracionSalon configuracion = salon.getConfiguracion() != null
                ? salon.getConfiguracion()
                : ConfiguracionSalon.porDefecto();
        reglasAgenda.validarHorario(inicio, fin, configuracion);

        // 6. No se cruza con otra cita del estilista que ocupe agenda.
        boolean hayCruce = citaRepository.existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(
                salon.getId(), estilista.getId(), ESTADOS_OCUPAN_AGENDA, fin, inicio);
        if (hayCruce) {
            throw new ReglaDeNegocioException("El estilista ya tiene una cita en ese horario.");
        }

        // 7. Se busca o crea el cliente, se copia el precio y se guarda con el estado y el origen.
        Cliente cliente = clienteService.buscarOCrear(
                salon, solicitud.clienteNombre(), solicitud.clienteTelefono());

        Cita cita = new Cita();
        cita.setSalon(salon);
        cita.setServicio(servicio);
        cita.setEstilista(estilista);
        cita.setCliente(cliente);
        cita.setInicio(inicio);
        cita.setFin(fin);
        cita.setEstado(estadoInicial);
        cita.setOrigen(origen);
        cita.setPrecio(servicio.getPrecio());
        cita.setNota(solicitud.nota() != null && !solicitud.nota().isBlank() ? solicitud.nota().trim() : null);

        Cita guardada = citaRepository.save(cita);
        return citaMapper.aRespuesta(guardada);
    }

    private Salon buscarSalonPorId(Long salonId) {
        if (salonId == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado."));
    }
}
