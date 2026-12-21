package com.devsenior.salon.auth.service;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.auth.dto.LoginRequest;
import com.devsenior.salon.auth.dto.RegistroRequest;
import com.devsenior.salon.auth.dto.TokenResponse;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.security.JwtService;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

@Service
public class AuthService {

    private static final long EXPIRACION_MINUTOS = 720;

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final String adminEmail;

    public AuthService(
            UsuarioRepository usuarioRepository,
            SalonRepository salonRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            @Value("${ADMIN_EMAIL:felipe@devsenior.com}")
            String adminEmail) {

        this.usuarioRepository = usuarioRepository;
        this.salonRepository = salonRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.adminEmail = normalizarEmail(adminEmail);
    }

    @Transactional
    public TokenResponse registrar(RegistroRequest request) {

        String email = normalizarEmail(request.getEmail());

        if (email.equals(adminEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ese correo está reservado para la cuenta administradora");
        }

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un usuario registrado con ese correo");
        }

        Salon salon = new Salon();

        salon.setNombre(
                request.getNombreSalon().trim());

        salon.setSlug(
                generarSlugUnico(
                        request.getNombreSalon()));

        salon.setCiudad(
                request.getCiudad().trim());

        salon.setDireccion(
                request.getDireccion().trim());

        salon = salonRepository.save(salon);

        Usuario usuario = new Usuario();

        usuario.setNombre(
                request.getNombreDueno().trim());

        usuario.setApellido(
                request.getApellidoDueno().trim());

        usuario.setEmail(email);

        usuario.setPassword(
                passwordEncoder.encode(
                        request.getPassword()));

        usuario.setRol(RolUsuario.DUENO);
        usuario.setActivo(true);
        usuario.setSalon(salon);

        usuario = usuarioRepository.save(usuario);

        return construirTokenResponse(usuario);
    }

    public TokenResponse login(LoginRequest request) {

        try {

            String email =
                    normalizarEmail(request.getEmail());

            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email,
                            request.getPassword()));

            Usuario usuario = usuarioRepository
                    .findByEmailIgnoreCase(email)
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.UNAUTHORIZED,
                                    "Credenciales inválidas"));

            return construirTokenResponse(usuario);

        } catch (AuthenticationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Credenciales inválidas");
        }
    }

    private TokenResponse construirTokenResponse(Usuario usuario) {

        Salon salon = usuario.getSalon();

        Long salonId =
                salon != null
                        ? salon.getId()
                        : null;

        String salonSlug =
                salon != null
                        ? salon.getSlug()
                        : null;

        String nombre = usuario.getNombre();

        if (usuario.getApellido() != null
                && !usuario.getApellido().isBlank()) {

            nombre = nombre + " " + usuario.getApellido();
        }

        return new TokenResponse(
                jwtService.issue(usuario),
                "Bearer",
                EXPIRACION_MINUTOS,
                usuario.getId(),
                nombre,
                usuario.getRol().name(),
                salonId,
                salonSlug
        );
    }

    private String normalizarEmail(String email) {

        return email == null
                ? ""
                : email.trim()
                .toLowerCase(Locale.ROOT);
    }

    private String generarSlugUnico(String nombreSalon) {

        String base =
                Salon.generarSlugBase(nombreSalon);

        String slug = base;
        int contador = 2;

        while (salonRepository.existsBySlug(slug)) {
            slug = base + "-" + contador++;
        }

        return slug;
    }
}