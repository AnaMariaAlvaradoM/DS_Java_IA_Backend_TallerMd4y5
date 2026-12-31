package com.devsenior.sillon.controller;

import com.devsenior.sillon.entity.Tenant;
import com.devsenior.sillon.entity.Usuario;
import com.devsenior.sillon.repository.TenantRepository;
import com.devsenior.sillon.repository.UsuarioRepository;
import com.devsenior.sillon.security.JwtService;
import java.lang.reflect.Method;
import java.util.ArrayList;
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
    public ResponseEntity<?> register(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> payload = body != null ? body : Map.of();

        String email = stringOrNull(payload.get("email"));
        String password = stringOrNull(payload.get("password"));
        List<String> faltantes = new ArrayList<>();
        if (email == null || email.isBlank()) faltantes.add("email");
        if (password == null || password.isBlank()) faltantes.add("password");

        if (!faltantes.isEmpty()) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("error", "Campos obligatorios faltantes: " + String.join(", ", faltantes));
            err.put("campos", faltantes);
            return ResponseEntity.badRequest().body(err);
        }

        String emailNormalizado = email.trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "El correo ya existe", "campo", "email"));
        }

        String nombre = Optional.ofNullable(stringOrNull(payload.get("nombre")))
                .filter(s -> !s.isBlank())
                .orElse("Dueño");
        String rol = Optional.ofNullable(stringOrNull(payload.get("rol")))
                .filter(s -> !s.isBlank())
                .orElse("DUENO")
                .trim()
                .toUpperCase();

        Tenant tenant;
        try {
            tenant = resolverOCrearTenant(payload);
        } catch (DataIntegrityViolationException ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Conflicto al crear el salón"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "No se pudo crear el salón: " + ex.getMessage()));
        }

        Usuario usuario = new Usuario();
        usuario.setTenant(tenant);
        usuario.setNombre(nombre.trim());
        usuario.setEmail(emailNormalizado);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setRol(rol);
        usuario.setActivo(true);

        Usuario guardado;
        try {
            guardado = usuarioRepository.save(usuario);
        } catch (DataIntegrityViolationException ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "El correo ya existe", "campo", "email"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Error al guardar usuario: " + ex.getMessage()));
        }

        String token;
        try {
            token = emitirToken(guardado);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al generar JWT: " + ex.getMessage()));
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", token);
        response.put("accessToken", token);
        response.put("id", guardado.getId());
        response.put("email", guardado.getEmail());
        response.put("nombre", guardado.getNombre());
        response.put("rol", guardado.getRol());
        response.put("tenantId", tenant != null ? tenant.getId() : null);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> payload = body != null ? body : Map.of();

        String email = stringOrNull(payload.get("email"));
        String password = stringOrNull(payload.get("password"));
        List<String> faltantes = new ArrayList<>();
        if (email == null || email.isBlank()) faltantes.add("email");
        if (password == null || password.isBlank()) faltantes.add("password");

        if (!faltantes.isEmpty()) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("error", "Campos obligatorios faltantes: " + String.join(", ", faltantes));
            err.put("campos", faltantes);
            return ResponseEntity.badRequest().body(err);
        }

        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(email.trim().toLowerCase());
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Credenciales invalidas"));
        }

        Usuario usuario = usuarioOpt.get();
        if (!usuario.isActivo() || usuario.getPassword() == null
                || !passwordEncoder.matches(password, usuario.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Credenciales invalidas"));
        }

        String token;
        try {
            token = emitirToken(usuario);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al generar JWT: " + ex.getMessage()));
        }

        String rol = usuario.getRol() != null ? usuario.getRol().toUpperCase() : "DUENO";
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", token);
        response.put("accessToken", token);
        response.put("email", usuario.getEmail());
        response.put("rol", rol);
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
            }
        }

        String nombreSalon = Optional.ofNullable(stringOrNull(body.get("salon")))
                .or(() -> Optional.ofNullable(stringOrNull(body.get("nombreSalon"))))
                .or(() -> Optional.ofNullable(stringOrNull(body.get("tenantNombre"))))
                .or(() -> Optional.ofNullable(stringOrNull(body.get("nombre"))))
                .filter(s -> !s.isBlank())
                .orElse("Salón " + System.currentTimeMillis());

        Tenant nuevo = new Tenant();
        nuevo.setNombre(nombreSalon.trim());
        invocarSiExiste(nuevo, "setActivo", Boolean.TRUE);
        invocarSiExiste(nuevo, "setPlan", "GRATIS");
        invocarSiExiste(nuevo, "setCreditosIa", 10);
        invocarSiExiste(nuevo, "setCreditos", 10);
        return tenantRepository.save(nuevo);
    }

    private void invocarSiExiste(Object target, String methodName, Object value) {
        for (Method m : target.getClass().getMethods()) {
            if (m.getName().equals(methodName) && m.getParameterCount() == 1) {
                try {
                    m.invoke(target, value);
                } catch (Exception ignored) {
                }
                return;
            }
        }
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