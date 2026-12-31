package com.devsenior.sillon.controller;

import com.devsenior.sillon.entity.Tenant;
import com.devsenior.sillon.entity.Usuario;
import com.devsenior.sillon.repository.TenantRepository;
import com.devsenior.sillon.repository.UsuarioRepository;
import com.devsenior.sillon.security.JwtService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/auth", "/auth"})
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(
            UsuarioRepository usuarioRepository,
            TenantRepository tenantRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping({"/register", "/registro"})
    public ResponseEntity<?> register(@RequestBody Map<String, Object> body) {
        String email = stringOrNull(body.get("email"));
        String password = stringOrNull(body.get("password"));
        String nombre = Optional.ofNullable(stringOrNull(body.get("nombre")))
                .filter(s -> !s.isBlank())
                .orElse("Dueño");
        String rol = Optional.ofNullable(stringOrNull(body.get("rol")))
                .filter(s -> !s.isBlank())
                .orElse("DUENO");

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email y password obligatorios"));
        }

        String emailNormalizado = email.trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "El correo ya existe"));
        }

        Tenant tenant;
        try {
            tenant = resolverOCrearTenant(body);
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Conflicto al crear el salón"));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al resolver el salón"));
        }

        Usuario usuario = new Usuario();
        usuario.setTenant(tenant);
        usuario.setNombre(nombre.trim());
        usuario.setEmail(emailNormalizado);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setRol(rol.trim().toUpperCase());
        usuario.setActivo(true);

        Usuario guardado;
        try {
            guardado = usuarioRepository.save(usuario);
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "El correo ya existe"));
        }

        String token = emitirToken(guardado);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", token);
        response.put("id", guardado.getId());
        response.put("email", guardado.getEmail());
        response.put("nombre", guardado.getNombre());
        response.put("rol", guardado.getRol());
        response.put("tenantId", tenant != null ? tenant.getId() : null);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, Object> body) {
        String email = stringOrNull(body.get("email"));
        String password = stringOrNull(body.get("password"));

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Credenciales incompletas"));
        }

        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(email.trim().toLowerCase());
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Credenciales invalidas"));
        }

        Usuario usuario = usuarioOpt.get();
        if (!usuario.isActivo() || !passwordEncoder.matches(password, usuario.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Credenciales invalidas"));
        }

        String token = emitirToken(usuario);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", token);
        response.put("email", usuario.getEmail());
        response.put("rol", usuario.getRol());
        response.put("tenantId", usuario.getTenant() != null ? usuario.getTenant().getId() : null);

        return ResponseEntity.ok(response);
    }

    private Tenant resolverOCrearTenant(Map<String, Object> body) {
        Object tenantIdRaw = body.get("tenantId");
        if (tenantIdRaw != null) {
            try {
                Long tenantId = Long.valueOf(tenantIdRaw.toString());
                Optional<Tenant> existente = tenantRepository.findById(tenantId);
                if (existente.isPresent()) {
                    return existente.get();
                }
            } catch (NumberFormatException ignored) {
                // Si no es numérico, se crea uno nuevo abajo
            }
        }

        String nombreSalon = Optional.ofNullable(stringOrNull(body.get("salon")))
                .or(() -> Optional.ofNullable(stringOrNull(body.get("nombreSalon"))))
                .or(() -> Optional.ofNullable(stringOrNull(body.get("tenantNombre"))))
                .filter(s -> !s.isBlank())
                .orElse("Salón " + System.currentTimeMillis());

        Tenant nuevo = new Tenant();
        nuevo.setNombre(nombreSalon.trim());
        return tenantRepository.save(nuevo);
    }

    private String emitirToken(Usuario usuario) {
        String rol = usuario.getRol() != null ? usuario.getRol().toUpperCase() : "DUENO";
        Long tenantId = usuario.getTenant() != null ? usuario.getTenant().getId() : null;

        UserDetails userDetails = User.withUsername(usuario.getEmail())
                .password(usuario.getPassword())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + rol)))
                .build();

        return jwtService.generateToken(userDetails, tenantId, rol);
    }

    private String stringOrNull(Object value) {
        return value == null ? null : value.toString();
    }
}