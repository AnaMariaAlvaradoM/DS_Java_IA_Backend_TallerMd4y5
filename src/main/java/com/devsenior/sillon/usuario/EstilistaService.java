package com.devsenior.sillon.usuario;

import com.devsenior.sillon.compartido.excepciones.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepciones.ReglaNegocioException;

import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

import com.devsenior.sillon.usuario.dto.EstilistaRequest;
import com.devsenior.sillon.usuario.dto.EstilistaResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class EstilistaService {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final EstilistaMapper estilistaMapper;
    private final PasswordEncoder passwordEncoder;
    private final int limiteEstilistasGratis;

    public EstilistaService(
            UsuarioRepository usuarioRepository,
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            EstilistaMapper estilistaMapper,
            PasswordEncoder passwordEncoder,
            @Value("${sillon.limite-estilistas-gratis}")
            int limiteEstilistasGratis) {

        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.estilistaMapper = estilistaMapper;
        this.passwordEncoder = passwordEncoder;
        this.limiteEstilistasGratis = limiteEstilistasGratis;
    }

    @Transactional
    public EstilistaResponse crearEstilista(
            Long salonId, EstilistaRequest request) {

        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Salón no encontrado"));

        // 1. Validar límite del plan
        validarLimitePlan(salon);

        // 2. Validar correo único
        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByEmail(email)) {
            throw new ReglaNegocioException(
                    "El correo ya está registrado");
        }

        // 3. Validar servicios del salón
        Set<Servicio> servicios = new HashSet<>();

        for (Long servicioId : request.servicioIds()) {

            Servicio servicio = servicioRepository
                    .findByIdAndSalonId(servicioId, salonId)
                    .orElseThrow(() ->
                            new RecursoNoEncontradoException(
                                    "Servicio no encontrado"));

            servicios.add(servicio);
        }

        // 4. Codificar contraseña
        String passwordCodificada =
                passwordEncoder.encode(request.password());

        // 5. Crear estilista
        Usuario estilista = estilistaMapper.toEntity(
                request,
                email,
                passwordCodificada,
                salon,
                servicios
        );

        // 6. Guardar estilista
        try {
            Usuario guardado =
                    usuarioRepository.saveAndFlush(estilista);

            return estilistaMapper.toResponse(guardado);

        } catch (DataIntegrityViolationException e) {
            throw new ReglaNegocioException(
                    "Conflicto al registrar el estilista");
        }
    }

    @Transactional(readOnly = true)
    public List<EstilistaResponse> listarEstilistas(Long salonId) {

        return usuarioRepository
                .findBySalonIdAndRol(salonId, Rol.ESTILISTA)
                .stream()
                .map(estilistaMapper::toResponse)
                .toList();
    }

    private void validarLimitePlan(Salon salon) {

        if (salon.getPlan() == Plan.GRATIS) {

            long cantidadEstilistas =
                    usuarioRepository.countBySalonIdAndRol(
                            salon.getId(), Rol.ESTILISTA);

            if (cantidadEstilistas >= limiteEstilistasGratis) {
                throw new PagoRequeridoException(
                        "Has alcanzado el límite de estilistas "
                                + "del plan GRATIS. Actualiza al plan PRO");
            }
        }
    }
}