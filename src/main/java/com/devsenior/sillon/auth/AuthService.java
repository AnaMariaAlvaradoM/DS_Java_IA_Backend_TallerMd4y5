package com.devsenior.sillon.auth;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.JwtService;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final GeneradorSlug generadorSlug;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock reloj;
    private final int creditosRegistro;

    public AuthService(UsuarioRepository usuarioRepository,
                       SalonRepository salonRepository,
                       GeneradorSlug generadorSlug,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       Clock reloj,
                       @Value("${sillon.negocio.creditos-registro:10}") int creditosRegistro) {
        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.generadorSlug = generadorSlug;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.reloj = reloj;
        this.creditosRegistro = creditosRegistro;
    }

    @Transactional
    public RespuestaAutenticacion registrar(RegistroRequest request) {
        String email = normalizarEmail(request.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ReglaNegocioException("El correo ya está registrado");
        }

        String slug = generadorSlug.generar(request.salonNombre());
        LocalDateTime fechaCreacion = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        Salon salon = new Salon(request.salonNombre().trim(), slug, request.ciudad().trim(),
                request.direccion().trim(), request.telefono().trim(), Plan.GRATIS, creditosRegistro,
                ConfiguracionSalon.porDefecto(), fechaCreacion);
        salon = salonRepository.save(salon);

        Usuario usuario = new Usuario(request.nombre().trim(), email,
                passwordEncoder.encode(request.password()), Rol.DUENO, true, salon);
        usuario = usuarioRepository.save(usuario);

        return respuesta(usuario, salon);
    }

    @Transactional(readOnly = true)
    public RespuestaAutenticacion login(LoginRequest request) {
        String email = normalizarEmail(request.email());
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new CredencialesInvalidasException("Correo o contraseña incorrectos"));
        if (!usuario.isActivo() || !passwordEncoder.matches(request.password(), usuario.getPassword())) {
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos");
        }
        return respuesta(usuario, usuario.getSalon());
    }

    private RespuestaAutenticacion respuesta(Usuario usuario, Salon salon) {
        String token = jwtService.generarToken(usuario);
        return new RespuestaAutenticacion(token, "Bearer", jwtService.getExpiracionMinutos(),
                usuario.getId(), usuario.getNombre(), usuario.getRol(), salon.getId(), salon.getSlug());
    }

    private String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
