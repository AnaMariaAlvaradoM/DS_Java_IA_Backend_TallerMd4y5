package com.devsenior.sillon.usuario;

import java.util.List;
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

/** Reglas del equipo de estilistas de un salón. */
@Service
public class EstilistaServicio {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final PasswordEncoder passwordEncoder;
    private final int limiteGratis;

    public EstilistaServicio(UsuarioRepository usuarioRepository, SalonRepository salonRepository,
            ServicioRepository servicioRepository, PasswordEncoder passwordEncoder,
            @Value("${sillon.plan-gratis.limite-estilistas}") int limiteGratis) {
        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.passwordEncoder = passwordEncoder;
        this.limiteGratis = limiteGratis;
    }

    /** Revisa en el orden de SPEC.md: límite del plan (402), correo (409) y servicios (404). */
    @Transactional
    public EstilistaRespuesta crear(Long salonId, EstilistaPeticion peticion) {
        // El bloqueo evita que dos peticiones simultáneas pasen juntas el límite del plan
        Salon salon = salonRepository.buscarConBloqueo(salonId)
                .orElseThrow(() -> new NoEncontradoException("El salón no existe"));

        if (salon.getPlan() == Plan.GRATIS
                && usuarioRepository.countBySalonIdAndRol(salonId, Rol.ESTILISTA) >= limiteGratis) {
            throw new PagoRequeridoException(
                    "El plan GRATIS permite máximo " + limiteGratis + " estilistas. Pase al plan PRO para agregar más");
        }
        if (usuarioRepository.existsByEmail(peticion.email())) {
            throw new ReglaNegocioException("Ese correo ya está registrado");
        }
        List<Servicio> servicios = buscarServicios(salonId, peticion.servicioIds());

        Usuario estilista = new Usuario(peticion.nombre().strip(), peticion.email(),
                passwordEncoder.encode(peticion.password()), Rol.ESTILISTA, salon);
        estilista.setServicios(servicios);
        return EstilistaRespuesta.de(usuarioRepository.save(estilista));
    }

    @Transactional(readOnly = true)
    public List<EstilistaRespuesta> listar(Long salonId) {
        return usuarioRepository.findBySalonIdAndRolOrderById(salonId, Rol.ESTILISTA).stream()
                .map(EstilistaRespuesta::de)
                .toList();
    }

    private List<Servicio> buscarServicios(Long salonId, List<Long> servicioIds) {
        Set<Long> sinRepetir = Set.copyOf(servicioIds);
        List<Servicio> servicios = servicioRepository.findByIdInAndSalonIdOrderById(sinRepetir, salonId);
        if (servicios.size() != sinRepetir.size()) {
            throw new NoEncontradoException("Alguno de los servicios no existe");
        }
        return servicios;
    }
}
