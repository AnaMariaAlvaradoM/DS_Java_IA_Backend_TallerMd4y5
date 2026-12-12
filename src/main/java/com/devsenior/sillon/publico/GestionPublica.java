package com.devsenior.sillon.publico;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cita.CitaRepositorio;
import com.devsenior.sillon.cita.CitaRespuesta;
import com.devsenior.sillon.cita.CitaSolicitud;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.GestionCitas;
import com.devsenior.sillon.cita.Cita;
import com.devsenior.sillon.cita.ReglasAgenda;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioMapper;
import com.devsenior.sillon.servicio.ServicioRepositorio;
import com.devsenior.sillon.servicio.ServicioRespuesta;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepositorio;

@Service
public class GestionPublica {

    private static final DateTimeFormatter HORA_12 = DateTimeFormatter.ofPattern("h:mm a",
            Locale.forLanguageTag("es-CO"));

    private final SalonRepositorio salones;
    private final ServicioRepositorio servicios;
    private final UsuarioRepositorio usuarios;
    private final CitaRepositorio citas;
    private final ServicioMapper mapper;
    private final ReglasAgenda reglas;
    private final GestionCitas gestionCitas;
    private final Clock reloj;

    public GestionPublica(SalonRepositorio salones, ServicioRepositorio servicios, UsuarioRepositorio usuarios,
                          CitaRepositorio citas, ServicioMapper mapper, ReglasAgenda reglas, GestionCitas gestionCitas,
                          Clock reloj) {
        this.salones = salones;
        this.servicios = servicios;
        this.usuarios = usuarios;
        this.citas = citas;
        this.mapper = mapper;
        this.reglas = reglas;
        this.gestionCitas = gestionCitas;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public SalonPublicoRespuesta obtenerSalon(String slug) {
        Salon salon = buscarSalon(slug);

        List<ServicioRespuesta> activos = servicios.findBySalonIdOrderById(salon.getId()).stream()
                .filter(Servicio::isActivo)
                .map(mapper::aRespuesta)
                .toList();

        List<SalonPublicoRespuesta.EstilistaPublico> estilistas = usuarios
                .findBySalonIdAndRolOrderById(salon.getId(), Rol.ESTILISTA).stream()
                .filter(Usuario::isActivo)
                .map(u -> new SalonPublicoRespuesta.EstilistaPublico(u.getId(), u.getNombre(),
                        u.getServicios().stream().filter(Servicio::isActivo).map(Servicio::getId).sorted().toList()))
                .toList();

        return new SalonPublicoRespuesta(salon.getNombre(), salon.getSlug(), salon.getCiudad(),
                salon.getDireccion(), salon.getTelefono(), textoHorario(salon.getConfiguracion()), activos,
                estilistas);
    }

    @Transactional(readOnly = true)
    public DisponibilidadRespuesta disponibilidad(String slug, Long servicioId, Long estilistaId, LocalDate fecha) {
        Salon salon = buscarSalon(slug);

        Servicio servicio = servicios.findByIdAndSalonId(servicioId, salon.getId())
                .filter(Servicio::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado"));

        Usuario estilista = usuarios.findByIdAndSalonIdAndRol(estilistaId, salon.getId(), Rol.ESTILISTA)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estilista no encontrado"));

        if (!estilista.ofreceServicio(servicio.getId())) {
            throw new ReglaNegocioException("El estilista no ofrece ese servicio");
        }

        List<Cita> ocupadas = citas.findByEstilistaIdAndEstadoInAndInicioGreaterThanEqualAndInicioLessThan(
                estilista.getId(), EstadoCita.ocupantes(), fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay());

        List<LocalTime> libres = reglas.horariosLibres(salon.getConfiguracion(), fecha,
                servicio.getDuracionMinutos(), ocupadas, LocalDateTime.now(reloj));

        return new DisponibilidadRespuesta(fecha, servicio.getNombre(), estilista.getNombre(),
                servicio.getDuracionMinutos(), libres);
    }

    public CitaRespuesta reservar(String slug, CitaSolicitud solicitud) {
        Salon salon = buscarSalon(slug);
        return gestionCitas.reservarEnLinea(salon.getId(), solicitud);
    }

    private Salon buscarSalon(String slug) {
        return salones.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
    }

    private String textoHorario(ConfiguracionSalon c) {
        String dias = c.isAbreDomingos() ? "Lunes a domingo" : "Lunes a sábado (domingos cerrado)";
        return dias + ", de " + hora(c.getHoraApertura()) + " a " + hora(c.getHoraCierre());
    }

    /** Java separa "a. m." con espacios especiales invisibles: se cambian por un espacio normal. */
    private String hora(LocalTime t) {
        return HORA_12.format(t).replace('\u00A0', ' ').replace('\u202F', ' ');
    }
}