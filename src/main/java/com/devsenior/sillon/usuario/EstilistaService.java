package com.devsenior.sillon.usuario;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

@Service
public class EstilistaService {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final PasswordEncoder passwordEncoder;
    private final EstilistaMapper estilistaMapper;
    private final int limiteEstilistasGratis;

    public EstilistaService(UsuarioRepository usuarioRepository,
                            SalonRepository salonRepository,
                            ServicioRepository servicioRepository,
                            PasswordEncoder passwordEncoder,
                            EstilistaMapper estilistaMapper,
                            @Value("${sillon.negocio.limite-estilistas-gratis:2}") int limiteEstilistasGratis) {
        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.passwordEncoder = passwordEncoder;
        this.estilistaMapper = estilistaMapper;
        this.limiteEstilistasGratis = limiteEstilistasGratis;
    }

    @Transactional
    public EstilistaResponse crear(Long salonId, EstilistaRequest request) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));

        if (salon.getPlan() == Plan.GRATIS
                && usuarioRepository.countBySalonIdAndRol(salonId, Rol.ESTILISTA) >= limiteEstilistasGratis) {
            throw new PagoRequeridoException(
                    "El plan GRATIS permite máximo " + limiteEstilistasGratis + " estilistas");
        }

        String email = normalizarEmail(request.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ReglaNegocioException("El correo ya está registrado");
        }

        Set<Long> servicioIds = new LinkedHashSet<>(request.servicioIds());
        List<Servicio> servicios = servicioRepository.findByIdInAndSalonId(servicioIds, salonId);
        if (servicios.size() != servicioIds.size()) {
            throw new NoEncontradoException("No se encontró uno de los servicios");
        }

        Usuario estilista = new Usuario(request.nombre().trim(), email,
                passwordEncoder.encode(request.password()), Rol.ESTILISTA, true, salon);
        estilista.setServicios(new HashSet<>(servicios));
        usuarioRepository.saveAndFlush(estilista);
        return estilistaMapper.toResponse(estilista);
    }

    @Transactional(readOnly = true)
    public List<EstilistaResponse> listar(Long salonId) {
        return usuarioRepository.findBySalonIdAndRolOrderByNombreAsc(salonId, Rol.ESTILISTA).stream()
                .map(estilistaMapper::toResponse)
                .toList();
    }

    private String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
