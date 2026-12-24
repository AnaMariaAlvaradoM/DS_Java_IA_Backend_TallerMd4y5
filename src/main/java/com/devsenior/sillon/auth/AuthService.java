package com.devsenior.sillon.auth;

import com.devsenior.sillon.auth.dto.AuthResponse;
import com.devsenior.sillon.auth.dto.LoginRequest;
import com.devsenior.sillon.auth.dto.RegistroRequest;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.CredencialesInvalidasException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.JwtService;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de registro de nuevos salones y autenticación de usuarios.
 */
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final GeneradorSlug generadorSlug;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final int creditosRegistro;

    public AuthService(
            UsuarioRepository usuarioRepository,
            SalonRepository salonRepository,
            GeneradorSlug generadorSlug,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            Clock clock,
            @Value("${sillon.negocio.creditos-registro:10}") int creditosRegistro
    ) {
        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.generadorSlug = generadorSlug;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.creditosRegistro = creditosRegistro;
    }

    /**
     * Registra en una sola transacción el salón inicial (plan GRATIS) y su usuario dueño.
     */
    @Transactional
    public AuthResponse registrar(RegistroRequest request) {
        String emailNormalizado = normalizarEmail(request.email());
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new ConflictoException("Ya existe una cuenta registrada con ese correo");
        }

        Salon salon = new Salon();
        salon.setNombre(request.salonNombre().trim());
        salon.setSlug(generadorSlug.generarSlugUnico(request.salonNombre()));
        salon.setCiudad(request.ciudad().trim());
        salon.setDireccion(request.direccion().trim());
        salon.setTelefono(request.telefono().trim());
        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(creditosRegistro);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        salon.setFechaCreacion(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        Salon salonGuardado = salonRepository.save(salon);

        Usuario dueno = new Usuario();
        dueno.setNombre(request.nombre().trim());
        dueno.setEmail(emailNormalizado);
        dueno.setPassword(passwordEncoder.encode(request.password()));
        dueno.setRol(Rol.DUENO);
        dueno.setActivo(true);
        dueno.setSalon(salonGuardado);
        Usuario duenoGuardado = usuarioRepository.save(dueno);

        return construirRespuesta(duenoGuardado, salonGuardado);
    }

    /**
     * Verifica credenciales sin revelar si falló el correo o la contraseña.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String emailNormalizado = normalizarEmail(request.email());
        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new CredencialesInvalidasException("Credenciales inválidas"));

        if (!usuario.isActivo() || !passwordEncoder.matches(request.password(), usuario.getPassword())) {
            throw new CredencialesInvalidasException("Credenciales inválidas");
        }

        return construirRespuesta(usuario, usuario.getSalon());
    }

    private AuthResponse construirRespuesta(Usuario usuario, Salon salon) {
        UsuarioPrincipal principal = new UsuarioPrincipal(
                usuario.getId(),
                salon.getId(),
                usuario.getEmail(),
                usuario.getPassword(),
                usuario.getRol(),
                usuario.isActivo()
        );
        String token = jwtService.generarToken(principal);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpiracionMinutos(),
                usuario.getId(),
                usuario.getNombre(),
                usuario.getRol(),
                salon.getId(),
                salon.getSlug()
        );
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
