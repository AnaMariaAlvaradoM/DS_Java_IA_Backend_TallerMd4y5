package com.devsenior.sillon.cita;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.cliente.GestionClientes;
import com.devsenior.sillon.compartido.AccionNoPermitidaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepositorio;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepositorio;

@Service
public class GestionCitas {

    private final CitaRepositorio citas;
    private final SalonRepositorio salones;
    private final ServicioRepositorio servicios;
    private final UsuarioRepositorio usuarios;
    private final GestionClientes clientes;
    private final ReglasAgenda reglas;
    private final Clock reloj;

    public GestionCitas(CitaRepositorio citas, SalonRepositorio salones, ServicioRepositorio servicios,
                        UsuarioRepositorio usuarios, GestionClientes clientes, ReglasAgenda reglas, Clock reloj) {
        this.citas = citas;
        this.salones = salones;
        this.servicios = servicios;
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    @Transactional
    public CitaRespuesta crearDelSalon(Long salonId, CitaSolicitud solicitud) {
        return CitaRespuesta.de(agendar(salonId, solicitud, EstadoCita.CONFIRMADA, OrigenCita.SALON));
    }

    @Transactional
    public CitaRespuesta reservarEnLinea(Long salonId, CitaSolicitud solicitud) {
        return CitaRespuesta.de(agendar(salonId, solicitud, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA));
    }

    @Transactional(readOnly = true)
    public List<CitaRespuesta> listar(UsuarioPrincipal principal, LocalDate fecha) {
        LocalDate dia = fecha != null ? fecha : LocalDate.now(reloj);
        LocalDateTime desde = dia.atStartOfDay();
        LocalDateTime hasta = dia.plusDays(1).atStartOfDay();
        List<Cita> encontradas = principal.getRol() == Rol.ESTILISTA
                ? citas.findBySalonIdAndEstilistaIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicio(
                principal.getSalonId(), principal.getId(), desde, hasta)
                : citas.findBySalonIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicio(
                principal.getSalonId(), desde, hasta);
        return encontradas.stream().map(CitaRespuesta::de).toList();
    }

    @Transactional
    public CitaRespuesta cambiarEstado(UsuarioPrincipal principal, Long citaId, EstadoCita destino) {
        // 1. Existe en mi salón (404)
        Cita cita = citas.findByIdAndSalonId(citaId, principal.getSalonId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));

        // 2. Permisos del estilista: solo las suyas (404) y solo COMPLETADA o NO_ASISTIO (403)
        if (principal.getRol() == Rol.ESTILISTA) {
            if (!cita.getEstilista().getId().equals(principal.getId())) {
                throw new RecursoNoEncontradoException("Cita no encontrada");
            }
            if (destino != EstadoCita.COMPLETADA && destino != EstadoCita.NO_ASISTIO) {
                throw new AccionNoPermitidaException("Un estilista solo puede marcar sus citas como COMPLETADA o NO_ASISTIO");
            }
        }

        // 3. Transición válida (409)
        if (!cita.getEstado().puedePasarA(destino)) {
            throw new ReglaNegocioException(
                    "No se puede pasar una cita de " + cita.getEstado() + " a " + destino);
        }

        cita.setEstado(destino);
        return CitaRespuesta.de(citas.saveAndFlush(cita));
    }

    private Cita agendar(Long salonId, CitaSolicitud s, EstadoCita estado, OrigenCita origen) {
        // 1. Servicio del salón y activo
        Servicio servicio = servicios.findByIdAndSalonId(s.servicioId(), salonId)
                .filter(Servicio::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado"));

        // 2. Estilista del salón, activo y que ofrece el servicio
        Usuario estilista = usuarios.findByIdAndSalonIdAndRol(s.estilistaId(), salonId, Rol.ESTILISTA)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estilista no encontrado"));
        if (!estilista.ofreceServicio(servicio.getId())) {
            throw new ReglaNegocioException("El estilista no ofrece ese servicio");
        }

        // 3. Fin = inicio + duración
        LocalDateTime inicio = s.inicio();
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());

        // 4. No en el pasado (reloj del proyecto)
        if (inicio.isBefore(LocalDateTime.now(reloj))) {
            throw new ReglaNegocioException("No se puede agendar una cita en el pasado");
        }

        // 5. Horario del salón
        Salon salon = salones.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
        reglas.validarHorario(salon.getConfiguracion(), inicio, fin);

        // 6. Sin cruces con citas que ocupan agenda
        if (citas.existsByEstilistaIdAndEstadoInAndInicioLessThanAndFinGreaterThan(estilista.getId(),
                EstadoCita.ocupantes(), fin, inicio)) {
            throw new ReglaNegocioException("El estilista ya tiene una cita en ese horario");
        }

        // 7. Cliente, precio copiado y guardado
        Cliente cliente = clientes.buscarOCrear(salonId, s.clienteNombre(), s.clienteTelefono());
        Cita cita = new Cita();
        cita.setSalon(salon);
        cita.setCliente(cliente);
        cita.setEstilista(estilista);
        cita.setServicio(servicio);
        cita.setInicio(inicio);
        cita.setFin(fin);
        cita.setPrecio(servicio.getPrecio());
        cita.setEstado(estado);
        cita.setOrigen(origen);
        cita.setNota(s.nota() == null ? null : s.nota().trim());
        return citas.saveAndFlush(cita);
    }
}