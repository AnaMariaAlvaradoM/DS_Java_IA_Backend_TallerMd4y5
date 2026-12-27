package com.devsenior.sillon.publico;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cita.ReglasAgenda;
import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.Textos;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

/** Datos del salón que puede ver cualquier persona, sin iniciar sesión. */
@Service
public class CatalogoPublicoServicio {

    private static final String SIN_SERVICIOS = "El salón todavía no tiene servicios publicados.";

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ReglasAgenda reglasAgenda;

    public CatalogoPublicoServicio(SalonRepository salonRepository, ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository, ReglasAgenda reglasAgenda) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.reglasAgenda = reglasAgenda;
    }

    /** Lo que el chatbot puede contar del salón, escrito desde la base de datos. */
    @Transactional(readOnly = true)
    public ConocimientoSalon conocimiento(String slug) {
        Salon salon = buscar(slug);
        String catalogo = servicioRepository.findBySalonIdAndActivoTrueOrderById(salon.getId()).stream()
                .map(CatalogoPublicoServicio::describir)
                .collect(Collectors.joining("\n"));
        return new ConocimientoSalon(salon.getId(), Textos.enUnaLinea(salon.getNombre()),
                Textos.enUnaLinea(salon.getDireccion() + ", " + salon.getCiudad()),
                reglasAgenda.describirHorario(salon.getConfiguracion()),
                catalogo.isEmpty() ? SIN_SERVICIOS : catalogo);
    }

    /** Ejemplo: "- Corte clásico: 45 minutos, $35.000". */
    private static String describir(Servicio servicio) {
        return "- " + Textos.enUnaLinea(servicio.getNombre()) + ": " + servicio.getDuracionMinutos() + " minutos, "
                + Textos.pesos(servicio.getPrecio());
    }

    @Transactional(readOnly = true)
    public SalonPublicoRespuesta ver(String slug) {
        Salon salon = buscar(slug);
        List<ServicioPublico> servicios = servicioRepository.findBySalonIdAndActivoTrueOrderById(salon.getId())
                .stream()
                .map(ServicioPublico::de)
                .toList();
        List<EstilistaPublico> estilistas = usuarioRepository
                .findBySalonIdAndRolOrderById(salon.getId(), Rol.ESTILISTA)
                .stream()
                .filter(Usuario::isActivo)
                .map(EstilistaPublico::de)
                .toList();
        return new SalonPublicoRespuesta(salon.getNombre(), salon.getSlug(), salon.getCiudad(), salon.getDireccion(),
                salon.getTelefono(), reglasAgenda.describirHorario(salon.getConfiguracion()), servicios, estilistas);
    }

    private Salon buscar(String slug) {
        return salonRepository.findBySlug(slug)
                .orElseThrow(() -> new NoEncontradoException("El salón no existe"));
    }
}
