package com.devsenior.sillon.usuario;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.auth.AuthService;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.NegocioProperties;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.dto.EstilistaDTO;
import com.devsenior.sillon.usuario.dto.EstilistaRequest;

@Service
public class EstilistaService {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioMapper usuarioMapper;
    private final NegocioProperties negocio;

    public EstilistaService(UsuarioRepository usuarioRepository, SalonRepository salonRepository,
                            ServicioRepository servicioRepository, PasswordEncoder passwordEncoder,
                            UsuarioMapper usuarioMapper, NegocioProperties negocio) {
        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioMapper = usuarioMapper;
        this.negocio = negocio;
    }

    /**
     * Orden de validación (SPEC): límite del plan (402) → correo único (409) → servicios del salón (404).
     */
    @Transactional
    public EstilistaDTO crear(Long salonId, EstilistaRequest request) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El salón no existe"));
        verificarLimiteDelPlan(salon);

        String email = AuthService.normalizarEmail(request.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo");
        }

        Usuario estilista = new Usuario();
        estilista.setNombre(request.nombre().trim());
        estilista.setEmail(email);
        estilista.setPassword(passwordEncoder.encode(request.password()));
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setSalon(salon);
        estilista.setServicios(serviciosDelSalon(salonId, request.servicioIds()));
        return usuarioMapper.aEstilistaDTO(usuarioRepository.save(estilista));
    }

    @Transactional(readOnly = true)
    public List<EstilistaDTO> listar(Long salonId) {
        return usuarioRepository.findBySalonIdAndRolOrderByIdAsc(salonId, Rol.ESTILISTA).stream()
                .map(usuarioMapper::aEstilistaDTO)
                .toList();
    }

    private void verificarLimiteDelPlan(Salon salon) {
        if (salon.getPlan() == Plan.PRO) {
            return;
        }
        long estilistas = usuarioRepository.countBySalonIdAndRol(salon.getId(), Rol.ESTILISTA);
        if (estilistas >= negocio.limiteEstilistasGratis()) {
            throw new PagoRequeridoException("El plan GRATIS permite máximo " + negocio.limiteEstilistasGratis()
                    + " estilistas. Active el plan PRO para agregar más");
        }
    }

    private Set<Servicio> serviciosDelSalon(Long salonId, List<Long> servicioIds) {
        Set<Long> idsUnicos = new LinkedHashSet<>(servicioIds);
        List<Servicio> encontrados = servicioRepository.findByIdInAndSalonId(idsUnicos, salonId);
        if (encontrados.size() != idsUnicos.size()) {
            throw new RecursoNoEncontradoException("Uno o más servicios no existen en el salón");
        }
        return new LinkedHashSet<>(encontrados);
    }
}
