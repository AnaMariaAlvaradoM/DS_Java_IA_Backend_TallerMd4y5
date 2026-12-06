package com.devsenior.sillon.publico;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.publico.dto.SalonPublicoDTO;
import com.devsenior.sillon.publico.dto.SalonPublicoDTO.EstilistaPublicoDTO;
import com.devsenior.sillon.publico.dto.SalonPublicoDTO.ServicioPublicoDTO;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.salon.TextoHorario;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.UsuarioRepository;

/**
 * Arma, por slug, los datos públicos del salón: el catálogo real de la base de datos.
 */
@Service
public class CatalogoService {

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;

    public CatalogoService(SalonRepository salonRepository, ServicioRepository servicioRepository,
                           UsuarioRepository usuarioRepository) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public Salon buscarPorSlug(String slug) {
        return salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("El salón no existe"));
    }

    @Transactional(readOnly = true)
    public SalonPublicoDTO catalogo(String slug) {
        Salon salon = buscarPorSlug(slug);
        List<ServicioPublicoDTO> servicios = serviciosActivos(salon.getId()).stream()
                .map(servicio -> new ServicioPublicoDTO(servicio.getId(), servicio.getNombre(),
                        servicio.getDescripcion(), servicio.getDuracionMinutos(), servicio.getPrecio()))
                .toList();
        List<EstilistaPublicoDTO> estilistas = usuarioRepository
                .findBySalonIdAndRolAndActivoTrueOrderByIdAsc(salon.getId(), Rol.ESTILISTA).stream()
                .map(estilista -> new EstilistaPublicoDTO(estilista.getId(), estilista.getNombre(),
                        estilista.getServicios().stream().map(Servicio::getId).toList()))
                .toList();
        return new SalonPublicoDTO(salon.getNombre(), salon.getSlug(), salon.getCiudad(), salon.getDireccion(),
                salon.getTelefono(), TextoHorario.describir(salon.getConfiguracion()), servicios, estilistas);
    }

    /**
     * Texto del catálogo para el chatbot: una línea por servicio activo con su duración y precio.
     */
    @Transactional(readOnly = true)
    public String textoCatalogo(Long salonId) {
        List<Servicio> servicios = serviciosActivos(salonId);
        if (servicios.isEmpty()) {
            return "- El salón todavía no tiene servicios publicados.";
        }
        return servicios.stream()
                .map(servicio -> "- " + servicio.getNombre() + ": " + servicio.getDuracionMinutos() + " minutos, "
                        + formatoPesos(servicio.getPrecio()))
                .collect(Collectors.joining("\n"));
    }

    /**
     * 35000 → "$35.000" (pesos colombianos, punto como separador de miles).
     */
    public static String formatoPesos(int valor) {
        return "$" + String.format("%,d", valor).replace(',', '.');
    }

    private List<Servicio> serviciosActivos(Long salonId) {
        return servicioRepository.findBySalonIdAndActivoTrueOrderByIdAsc(salonId);
    }
}
