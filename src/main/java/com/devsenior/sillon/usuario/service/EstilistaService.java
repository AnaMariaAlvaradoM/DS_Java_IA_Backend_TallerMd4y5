package com.devsenior.sillon.usuario.service;

import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.servicio.repository.ServicioRepository;
import com.devsenior.sillon.usuario.dto.RespuestaEstilista;
import com.devsenior.sillon.usuario.dto.SolicitudEstilista;
import com.devsenior.sillon.usuario.mapper.EstilistaMapper;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Casos de uso para la gestión de estilistas dentro de un salón.
 */
@Service
public class EstilistaService {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final PasswordEncoder passwordEncoder;
    private final EstilistaMapper estilistaMapper;
    private final int limiteEstilistasGratis;

    public EstilistaService(
            UsuarioRepository usuarioRepository,
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            PasswordEncoder passwordEncoder,
            EstilistaMapper estilistaMapper,
            @Value("${sillon.negocio.limite-estilistas-gratis:2}") int limiteEstilistasGratis
    ) {
        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.passwordEncoder = passwordEncoder;
        this.estilistaMapper = estilistaMapper;
        this.limiteEstilistasGratis = limiteEstilistasGratis;
    }

    /**
     * Crea un estilista aplicando el orden de validaciones: límite de plan (402),
     * correo único en la plataforma (409) y servicios pertenecientes al salón (404).
     */
    @Transactional
    public RespuestaEstilista crear(Long salonId, SolicitudEstilista solicitud) {
        Salon salon = buscarSalonPorId(salonId);

        if (salon.getPlan() == Plan.GRATIS) {
            long estilistasActuales = usuarioRepository.countBySalonIdAndRol(salonId, Rol.ESTILISTA);
            if (estilistasActuales >= limiteEstilistasGratis) {
                throw new PagoRequeridoException("El plan GRATIS permite máximo " + limiteEstilistasGratis + " estilistas.");
            }
        }

        String correoNormalizado = normalizarCorreo(solicitud.email());
        if (usuarioRepository.existsByEmail(correoNormalizado)) {
            throw new ReglaDeNegocioException("El correo electrónico ya está registrado.");
        }

        Set<Servicio> servicios = buscarServiciosDelSalon(solicitud.servicioIds(), salonId);
        String passwordHash = passwordEncoder.encode(solicitud.password());

        Usuario estilista = estilistaMapper.aEntidad(solicitud, salon, correoNormalizado, passwordHash, servicios);
        Usuario guardado = usuarioRepository.save(estilista);
        return estilistaMapper.aRespuesta(guardado);
    }

    /**
     * Lista los estilistas del salón ordenados por nombre.
     */
    @Transactional(readOnly = true)
    public List<RespuestaEstilista> listar(Long salonId) {
        if (salonId == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        return usuarioRepository.findBySalonIdAndRolOrderByNombreAsc(salonId, Rol.ESTILISTA).stream()
                .map(estilistaMapper::aRespuesta)
                .toList();
    }

    private Set<Servicio> buscarServiciosDelSalon(List<Long> servicioIds, Long salonId) {
        Set<Long> idsUnicos = new LinkedHashSet<>(servicioIds);
        List<Servicio> encontrados = servicioRepository.findByIdInAndSalonId(idsUnicos, salonId);
        if (encontrados.size() != idsUnicos.size()) {
            throw new RecursoNoEncontradoException("Uno o más servicios no existen o no pertenecen al salón.");
        }
        return new LinkedHashSet<>(encontrados);
    }

    private Salon buscarSalonPorId(Long salonId) {
        if (salonId == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        return salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado."));
    }

    private String normalizarCorreo(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
