package com.devsenior.salon.usuarios.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.model.TipoPlan;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.servicios.model.Servicio;
import com.devsenior.salon.servicios.repository.ServicioRepository;
import com.devsenior.salon.usuarios.dto.ActualizarUsuarioRequest;
import com.devsenior.salon.usuarios.dto.CrearEstilistaRequest;
import com.devsenior.salon.usuarios.dto.CrearUsuarioRequest;
import com.devsenior.salon.usuarios.dto.EstilistaResponse;
import com.devsenior.salon.usuarios.dto.UsuarioResponse;
import com.devsenior.salon.usuarios.mapper.UsuarioMapper;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final PasswordEncoder passwordEncoder;
    private final ServicioRepository servicioRepository;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            SalonRepository salonRepository,
            PasswordEncoder passwordEncoder,
            ServicioRepository servicioRepository) {

        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.passwordEncoder = passwordEncoder;
        this.servicioRepository = servicioRepository;
    }

    public EstilistaResponse crearEstilista(
            CrearEstilistaRequest request,
            UsuarioAutenticado actor) {

        validarDueno(actor);

        Salon salon = buscarSalon(actor.salonId());

        validarLimitePlan(salon);

        String email =
                normalizarEmail(request.getEmail());

        if (usuarioRepository
                .existsByEmailIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado");
        }

        List<Servicio> servicios =
                buscarServiciosDelSalon(
                        request.getServicioIds(),
                        salon.getId());

        Usuario estilista = new Usuario();

        estilista.setNombre(
                request.getNombre().trim());

        estilista.setEmail(email);

        estilista.setPassword(
                passwordEncoder.encode(
                        request.getPassword()));

        estilista.setRol(
                RolUsuario.ESTILISTA);

        estilista.setSalon(salon);

        estilista.setActivo(true);

        estilista.setServicios(servicios);

        try {
            Usuario guardado =
                    usuarioRepository.save(estilista);

            return toEstilistaResponse(guardado);

        } catch (DataIntegrityViolationException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado");
        }
    }

    public List<EstilistaResponse> listarEstilistas(
            UsuarioAutenticado actor) {

        validarDueno(actor);

        Long salonId =
                requireSalon(actor);

        return usuarioRepository
                .findAllBySalonIdAndRolAndActivoTrue(
                        salonId,
                        RolUsuario.ESTILISTA)
                .stream()
                .map(this::toEstilistaResponse)
                .toList();
    }

    private void validarLimitePlan(
            Salon salon) {

        if (salon.getPlan() != TipoPlan.GRATIS) {
            return;
        }

        long cantidadEstilistas =
                usuarioRepository
                        .countBySalonIdAndRolAndActivoTrue(
                                salon.getId(),
                                RolUsuario.ESTILISTA);

        if (cantidadEstilistas >= 2) {
            throw new ResponseStatusException(
                    HttpStatus.PAYMENT_REQUIRED,
                    "El plan GRATIS permite máximo 2 estilistas");
        }
    }

    private List<Servicio> buscarServiciosDelSalon(
            List<Long> servicioIds,
            Long salonId) {

        if (servicioIds == null
                || servicioIds.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe asignar al menos un servicio");
        }

        Set<Long> idsUnicos =
                servicioIds
                        .stream()
                        .collect(Collectors.toSet());

        List<Servicio> servicios =
                servicioRepository
                        .findAllById(idsUnicos);

        if (servicios.size() != idsUnicos.size()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Uno o más servicios no existen");
        }

        boolean servicioInvalido =
                servicios
                        .stream()
                        .anyMatch(servicio ->
                                servicio.getSalon() == null
                                        || !salonId.equals(
                                        servicio
                                                .getSalon()
                                                .getId())
                                        || !Boolean.TRUE.equals(
                                        servicio.getActivo()));

        if (servicioInvalido) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Uno o más servicios no pertenecen al salón");
        }

        return servicios;
    }

    private EstilistaResponse toEstilistaResponse(
            Usuario estilista) {

        List<String> nombresServicios =
                estilista.getServicios()
                        .stream()
                        .map(Servicio::getNombre)
                        .toList();

        return new EstilistaResponse(
                estilista.getId(),
                estilista.getNombre(),
                estilista.getEmail(),
                estilista.getActivo(),
                nombresServicios);
    }

    private Salon buscarSalon(
            Long salonId) {

        if (salonId == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Salón no encontrado");
        }

        return salonRepository
                .findById(salonId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Salón no encontrado"));
    }

    private void validarDueno(
            UsuarioAutenticado actor) {

        if (actor == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado");
        }

        if (actor.rol() != RolUsuario.DUENO) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el dueño puede administrar estilistas");
        }

        requireSalon(actor);
    }

    private String normalizarEmail(
            String email) {

        return email == null
                ? ""
                : email.trim()
                .toLowerCase(Locale.ROOT);
    }

    /*
     * Métodos anteriores conservados temporalmente para no romper
     * referencias existentes mientras se migra UsuarioController.
     */

    public UsuarioResponse crear(
            CrearUsuarioRequest request,
            UsuarioAutenticado actor) {

        if (actor.rol() != RolUsuario.ADMIN
                && actor.rol() != RolUsuario.DUENO) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el dueno puede administrar usuarios");
        }

        if (request.getRol() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rol es obligatorio");
        }

        if (request.getRol() == RolUsuario.ADMIN
                || request.getRol() == RolUsuario.DUENO
                && actor.rol() != RolUsuario.ADMIN) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes crear ese rol");
        }

        if (usuarioRepository
                .existsByEmailIgnoreCase(
                        request.getEmail())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado");
        }

        Usuario usuario = new Usuario();

        usuario.setNombre(request.getNombre());

        usuario.setEmail(
                normalizarEmail(
                        request.getEmail()));

        usuario.setPassword(
                passwordEncoder.encode(
                        request.getPassword()));

        usuario.setRol(
                request.getRol());

        usuario.setActivo(true);

        if (request.getRol() == RolUsuario.ESTILISTA
                && request.getServicioIds() != null
                && !request.getServicioIds().isEmpty()) {

            usuario.setServicios(
                    servicioRepository.findAllById(
                            request.getServicioIds()));
        }

        usuario.setSalon(
                buscarSalon(actor.salonId()));

        try {
            return UsuarioMapper.toResponse(
                    usuarioRepository.save(usuario));

        } catch (DataIntegrityViolationException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado");
        }
    }

    public List<UsuarioResponse> listarUsuarios(
            UsuarioAutenticado actor) {

        List<Usuario> usuarios =
                actor.rol() == RolUsuario.ADMIN
                        ? usuarioRepository.findAll()
                        : usuarioRepository.findAllBySalonId(
                        requireSalon(actor));

        return usuarios
                .stream()
                .map(UsuarioMapper::toResponse)
                .toList();
    }

    public UsuarioResponse buscarPorId(
            Long id,
            UsuarioAutenticado actor) {

        Usuario usuario =
                buscarUsuario(id, actor);

        return UsuarioMapper.toResponse(usuario);
    }

    public UsuarioResponse actualizar(
            Long id,
            ActualizarUsuarioRequest request,
            UsuarioAutenticado actor) {

        validarADMINODueno(actor);

        Usuario usuario =
                buscarUsuario(id, actor);

        usuario.setNombre(
                request.getNombre());

        return UsuarioMapper.toResponse(
                usuarioRepository.save(usuario));
    }

    public void eliminar(
            Long id,
            UsuarioAutenticado actor) {

        validarADMINODueno(actor);

        Usuario usuario =
                buscarUsuario(id, actor);

        usuarioRepository.delete(usuario);
    }

    private Usuario buscarUsuario(
            Long id,
            UsuarioAutenticado actor) {

        return (actor.rol() == RolUsuario.ADMIN
                ? usuarioRepository.findById(id)
                : usuarioRepository.findByIdAndSalonId(
                id,
                requireSalon(actor)))
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario no encontrado"));
    }

    private Long requireSalon(
            UsuarioAutenticado actor) {

        if (actor == null
                || actor.salonId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado");
        }

        return actor.salonId();
    }

    private void validarADMINODueno(
            UsuarioAutenticado actor) {

        if (actor.rol() != RolUsuario.ADMIN
                && actor.rol() != RolUsuario.DUENO) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el dueno puede administrar usuarios");
        }
    }
}