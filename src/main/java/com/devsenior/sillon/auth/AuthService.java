package com.devsenior.sillon.auth;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.auth.dto.AuthResponse;
import com.devsenior.sillon.auth.dto.LoginRequest;
import com.devsenior.sillon.auth.dto.RegistroRequest;
import com.devsenior.sillon.compartido.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.NegocioProperties;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.JwtService;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@Service
public class AuthService {

    private static final String TIPO_TOKEN = "Bearer";
    private static final String CREDENCIALES_INVALIDAS = "Correo o contraseña incorrectos";

    private final SalonRepository salonRepository;
    private final UsuarioRepository usuarioRepository;
    private final GeneradorSlug generadorSlug;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NegocioProperties negocio;
    private final Clock clock;

    public AuthService(SalonRepository salonRepository, UsuarioRepository usuarioRepository,
                       GeneradorSlug generadorSlug, PasswordEncoder passwordEncoder, JwtService jwtService,
                       NegocioProperties negocio, Clock clock) {
        this.salonRepository = salonRepository;
        this.usuarioRepository = usuarioRepository;
        this.generadorSlug = generadorSlug;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.negocio = negocio;
        this.clock = clock;
    }

    /**
     * Crea el salón (plan GRATIS, créditos de cortesía y horario por defecto) y su dueño en una sola transacción.
     */
    @Transactional
    public AuthResponse registrar(RegistroRequest request) {
        String email = normalizarEmail(request.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo");
        }

        Salon salon = new Salon();
        salon.setNombre(request.salonNombre().trim());
        salon.setSlug(generadorSlug.generarUnico(request.salonNombre()));
        salon.setCiudad(request.ciudad().trim());
        salon.setDireccion(request.direccion().trim());
        salon.setTelefono(request.telefono().trim());
        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(negocio.creditosRegistro());
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        salon.setFechaCreacion(LocalDateTime.now(clock));
        salonRepository.save(salon);

        Usuario dueno = new Usuario();
        dueno.setNombre(request.nombre().trim());
        dueno.setEmail(email);
        dueno.setPassword(passwordEncoder.encode(request.password()));
        dueno.setRol(Rol.DUENO);
        dueno.setActivo(true);
        dueno.setSalon(salon);
        usuarioRepository.save(dueno);

        return respuesta(dueno, salon);
    }

    /**
     * Responde 401 con un mensaje genérico, sin decir si falló el correo o la contraseña.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(normalizarEmail(request.email()))
                .orElseThrow(() -> new CredencialesInvalidasException(CREDENCIALES_INVALIDAS));
        if (!usuario.isActivo() || !passwordEncoder.matches(request.password(), usuario.getPassword())) {
            throw new CredencialesInvalidasException(CREDENCIALES_INVALIDAS);
        }
        return respuesta(usuario, usuario.getSalon());
    }

    public static String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private AuthResponse respuesta(Usuario usuario, Salon salon) {
        String token = jwtService.generarToken(UsuarioPrincipal.de(usuario));
        return new AuthResponse(token, TIPO_TOKEN, jwtService.getExpiraEnMinutos(), usuario.getId(),
                usuario.getNombre(), usuario.getRol(), salon.getId(), salon.getSlug());
    }
}
