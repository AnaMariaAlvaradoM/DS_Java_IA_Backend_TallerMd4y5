package com.devsenior.sillon.cita;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.ClienteServicio;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.NoEncontradoException;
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
public class CitaServicio {

    private final CitaRepository citaRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteServicio clienteServicio;
    private final ReglasAgenda reglasAgenda;
    private final Clock reloj;

    public CitaServicio(CitaRepository citaRepository, SalonRepository salonRepository,
            ServicioRepository servicioRepository, UsuarioRepository usuarioRepository,
            ClienteServicio clienteServicio, ReglasAgenda reglasAgenda, Clock reloj) {
        this.citaRepository = citaRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteServicio = clienteServicio;
        this.reglasAgenda = reglasAgenda;
        this.reloj = reloj;
    }

    /** Nace CONFIRMADA porque el dueño ya la revisó al crearla. */
    @Transactional
    public CitaRespuesta agendarDesdeSalon(Long salonId, CitaPeticion peticion) {
        // El bloqueo va primero: dos peticiones para la misma hora se atienden de a una
        Salon salon = salonRepository.buscarConBloqueo(salonId)
                .orElseThrow(CitaServicio::salonNoEncontrado);
        return agendar(salon, peticion, EstadoCita.CONFIRMADA, OrigenCita.SALON);
    }

    /**
     * Nace PENDIENTE porque el dueño todavía no la ha revisado. La respuesta muestra el nombre que escribió
     * quien reserva, no el guardado: si no, cualquiera podría averiguar de quién es un teléfono.
     */
    @Transactional
    public CitaRespuesta reservarEnLinea(String slug, CitaPeticion peticion) {
        Salon salon = salonRepository.buscarPorSlugConBloqueo(slug).orElseThrow(CitaServicio::salonNoEncontrado);
        return agendar(salon, peticion, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA)
                .conClienteNombre(peticion.clienteNombre().strip());
    }

    /** Horas libres de un estilista para un servicio. Un día cerrado o pasado devuelve la lista vacía. */
    @Transactional(readOnly = true)
    public DisponibilidadRespuesta disponibilidad(String slug, Long servicioId, Long estilistaId, LocalDate fecha) {
        Salon salon = salonRepository.findBySlug(slug).orElseThrow(CitaServicio::salonNoEncontrado);
        Servicio servicio = buscarServicio(salon, servicioId);
        Usuario estilista = buscarEstilistaQueOfrece(salon, estilistaId, servicio);
        List<Intervalo> ocupados = citaRepository
                .findBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(salon.getId(),
                        estilista.getId(), EstadoCita.queOcupanAgenda(), fecha.plusDays(1).atStartOfDay(),
                        fecha.atStartOfDay())
                .stream()
                .map(cita -> new Intervalo(cita.getInicio(), cita.getFin()))
                .toList();
        return new DisponibilidadRespuesta(fecha, servicio.getNombre(), estilista.getNombre(),
                servicio.getDuracionMinutos(), reglasAgenda.horariosLibres(salon.getConfiguracion(), fecha,
                        servicio.getDuracionMinutos(), ocupados, ahora()));
    }

    /** El dueño ve todas las citas del día; el estilista, solo las suyas. */
    @Transactional(readOnly = true)
    public List<CitaRespuesta> listar(UsuarioPrincipal usuario, LocalDate fecha) {
        LocalDate dia = fecha == null ? LocalDate.now(reloj) : fecha;
        LocalDateTime desde = dia.atStartOfDay();
        LocalDateTime hasta = dia.plusDays(1).atStartOfDay();
        List<Cita> citas = usuario.getRol() == Rol.ESTILISTA
                ? citaRepository.findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAscIdAsc(
                        usuario.getSalonId(), usuario.getId(), desde, hasta)
                : citaRepository.findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAscIdAsc(
                        usuario.getSalonId(), desde, hasta);
        return citas.stream().map(CitaRespuesta::de).toList();
    }

    @Transactional
    public CitaRespuesta cambiarEstado(UsuarioPrincipal usuario, Long citaId, EstadoCita destino) {
        Cita cita = citaRepository.findByIdAndSalonId(citaId, usuario.getSalonId())
                .orElseThrow(CitaServicio::citaNoEncontrada);
        if (usuario.getRol() == Rol.ESTILISTA) {
            validarPermisoDelEstilista(usuario, cita, destino);
        }
        if (!cita.getEstado().puedeCambiarA(destino)) {
            throw new ReglaNegocioException("Una cita " + cita.getEstado() + " no puede pasar a " + destino);
        }
        cita.cambiarEstado(destino, ahora());
        return CitaRespuesta.de(citaRepository.saveAndFlush(cita));
    }

    /** Solo se recuerda una cita que sigue en pie: PENDIENTE o CONFIRMADA. */
    @Transactional(readOnly = true)
    DatosRecordatorio datosParaRecordatorio(Long salonId, Long citaId) {
        Cita cita = citaRepository.findByIdAndSalonId(citaId, salonId).orElseThrow(CitaServicio::citaNoEncontrada);
        if (!cita.getEstado().ocupaAgenda()) {
            throw new ReglaNegocioException("No se puede recordar una cita " + cita.getEstado());
        }
        return DatosRecordatorio.de(cita);
    }

    /** Único camino para crear una cita. El orden de las revisiones es el de la guía del proyecto. */
    private CitaRespuesta agendar(Salon salon, CitaPeticion peticion, EstadoCita estado, OrigenCita origen) {
        Servicio servicio = buscarServicio(salon, peticion.servicioId());
        Usuario estilista = buscarEstilistaQueOfrece(salon, peticion.estilistaId(), servicio);

        Intervalo horario = new Intervalo(peticion.inicio(),
                peticion.inicio().plusMinutes(servicio.getDuracionMinutos()));
        LocalDateTime ahora = ahora();
        if (horario.inicio().isBefore(ahora)) {
            throw new ReglaNegocioException("No se puede agendar en el pasado");
        }
        reglasAgenda.validarHorario(salon.getConfiguracion(), horario);
        if (citaRepository.existsBySalonIdAndEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(salon.getId(),
                estilista.getId(), EstadoCita.queOcupanAgenda(), horario.fin(), horario.inicio())) {
            throw new ReglaNegocioException(estilista.getNombre() + " ya tiene una cita a esa hora");
        }

        Cliente cliente = clienteServicio.buscarOCrear(salon, peticion.clienteNombre(), peticion.clienteTelefono());
        return CitaRespuesta.de(citaRepository.save(new Cita(salon, cliente, estilista, servicio, horario, estado,
                origen, peticion.nota(), ahora)));
    }

    private Servicio buscarServicio(Salon salon, Long servicioId) {
        return servicioRepository.findByIdAndSalonId(servicioId, salon.getId())
                .filter(Servicio::isActivo)
                .orElseThrow(() -> new NoEncontradoException("El servicio no existe"));
    }

    private Usuario buscarEstilistaQueOfrece(Salon salon, Long estilistaId, Servicio servicio) {
        Usuario estilista = usuarioRepository
                .findByIdAndSalonIdAndRol(estilistaId, salon.getId(), Rol.ESTILISTA)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new NoEncontradoException("El estilista no existe"));
        if (!estilista.ofrece(servicio.getId())) {
            throw new ReglaNegocioException(estilista.getNombre() + " no ofrece " + servicio.getNombre());
        }
        return estilista;
    }

    private static void validarPermisoDelEstilista(UsuarioPrincipal usuario, Cita cita, EstadoCita destino) {
        if (!cita.getEstilista().getId().equals(usuario.getId())) {
            throw citaNoEncontrada();
        }
        if (destino != EstadoCita.COMPLETADA && destino != EstadoCita.NO_ASISTIO) {
            throw new AccionNoPermitidaException("Un estilista solo puede marcar COMPLETADA o NO_ASISTIO");
        }
    }

    private static NoEncontradoException salonNoEncontrado() {
        return new NoEncontradoException("El salón no existe");
    }

    private static NoEncontradoException citaNoEncontrada() {
        return new NoEncontradoException("La cita no existe");
    }

    /** En microsegundos, la precisión de la base de datos: así la respuesta coincide con lo guardado. */
    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MICROS);
    }
}
