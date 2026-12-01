package com.devsenior.sillon.auth;

import com.devsenior.sillon.auth.dto.AuthResponse;
import com.devsenior.sillon.auth.dto.LoginRequest;
import com.devsenior.sillon.auth.dto.RegistroRequest;
import com.devsenior.sillon.compartido.excepciones.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.excepciones.ReglaNegocioException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.seguridad.JwtService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuthService {

    // Dependencias
    private final SalonRepository salonRepository;
    private final UsuarioRepository usuarioRepository;
    private final GeneradorSlug generadorSlug;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final int creditosRegistro;

    // Constructor
    public AuthService(
            SalonRepository salonRepository,
            UsuarioRepository usuarioRepository,
            GeneradorSlug generadorSlug,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            Clock clock,
            @Value("${sillon.creditos-registro}") int creditosRegistro) {

        this.salonRepository = salonRepository;
        this.usuarioRepository = usuarioRepository;
        this.generadorSlug = generadorSlug;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.creditosRegistro = creditosRegistro;
    }

    // Registro
    @Transactional
    public AuthResponse registrar(RegistroRequest request) {

        String email = normalizarEmail(request.email());

        // Verificar correo duplicado
        if (usuarioRepository.existsByEmail(email)) {
            throw new ReglaNegocioException(
                    "El correo electrónico ya está registrado");
        }

        // Crear salón
        Salon salon = new Salon(
                request.salonNombre(),
                generadorSlug.generar(request.salonNombre()),
                request.ciudad(),
                request.direccion(),
                request.telefono(),
                Plan.GRATIS,
                creditosRegistro,
                ConfiguracionSalon.porDefecto(),
                null,
                LocalDateTime.now(clock)
        );

        salon = salonRepository.save(salon);

        // Crear usuario dueño
        Usuario usuario = new Usuario(
                request.nombre(),
                email,
                passwordEncoder.encode(request.password()),
                Rol.DUENO,
                true,
                salon
        );

        try {
            usuario = usuarioRepository.saveAndFlush(usuario);

        } catch (DataIntegrityViolationException ex) {
            throw new ReglaNegocioException(
                    "No fue posible registrar el usuario por un conflicto de datos");
        }

        return generarRespuesta(usuario);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        // 1. Validar datos recibidos
        if (request.email() == null || request.email().isBlank()
                || request.password() == null
                || request.password().isBlank()
                || request.password().getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new CredencialesInvalidasException(
                    "Credenciales inválidas");
        }

        // 2. Normalizar correo
        String email = normalizarEmail(request.email());

        // 3. Buscar usuario
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new CredencialesInvalidasException(
                        "Credenciales inválidas"));

        // 4. Verificar contraseña y estado
        if (!usuario.isActivo() ||
                !passwordEncoder.matches(
                        request.password(), usuario.getPassword())) {

            throw new CredencialesInvalidasException(
                    "Credenciales inválidas");
        }

        // 5. Generar token y respuesta
        return generarRespuesta(usuario);
    }

    // Métodos auxiliares

    private String normalizarEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private AuthResponse generarRespuesta(Usuario usuario) {

        String token = jwtService.generarToken(
                usuario.getEmail(),
                usuario.getRol().name(),
                usuario.getSalon().getId()
        );

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpiracionMinutos(),
                usuario.getId(),
                usuario.getNombre(),
                usuario.getRol(),
                usuario.getSalon().getId(),
                usuario.getSalon().getSlug()
        );
    }
}