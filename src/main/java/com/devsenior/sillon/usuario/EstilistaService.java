package com.devsenior.sillon.usuario;

import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.dto.EstilistaRequest;
import com.devsenior.sillon.usuario.dto.EstilistaResponse;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso para la gestión de estilistas del salón y control del límite del plan.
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
     * Crea un estilista respetando el orden de validación: límite del plan (402), correo único (409)
     * y pertenencia de los servicios al salón (404).
     */
    @Transactional
    public EstilistaResponse crear(Long salonId, EstilistaRequest request) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        if (salon.getPlan() == Plan.GRATIS
                && usuarioRepository.countBySalonIdAndRol(salonId, Rol.ESTILISTA) >= limiteEstilistasGratis) {
            throw new PagoRequeridoException(
                    "El plan GRATIS permite máximo " + limiteEstilistasGratis + " estilistas"
            );
        }

        String emailNormalizado = request.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new ConflictoException("Ya existe una cuenta registrada con ese correo");
        }

        Set<Long> idsUnicos = new LinkedHashSet<>(request.servicioIds());
        List<Servicio> servicios = servicioRepository.findByIdInAndSalonId(idsUnicos, salonId);
        if (servicios.size() != idsUnicos.size()) {
            throw new RecursoNoEncontradoException("Uno o más servicios no existen en el salón");
        }

        Usuario estilista = new Usuario();
        estilista.setNombre(request.nombre().trim());
        estilista.setEmail(emailNormalizado);
        estilista.setPassword(passwordEncoder.encode(request.password()));
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setSalon(salon);
        estilista.setServicios(new LinkedHashSet<>(servicios));

        Usuario guardado = usuarioRepository.save(estilista);
        return estilistaMapper.aRespuesta(guardado);
    }

    @Transactional(readOnly = true)
    public List<EstilistaResponse> listar(Long salonId) {
        return usuarioRepository.findBySalonIdAndRol(salonId, Rol.ESTILISTA).stream()
                .map(estilistaMapper::aRespuesta)
                .toList();
    }
}
