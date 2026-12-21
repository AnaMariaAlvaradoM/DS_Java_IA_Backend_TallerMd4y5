package com.salonia.service.impl;

import com.salonia.dto.request.LoginRequest;
import com.salonia.dto.request.RegisterRequest;
import com.salonia.dto.response.AuthResponse;
import com.salonia.entity.Salon;
import com.salonia.entity.Usuario;
import com.salonia.exception.EntityNotFoundException;
import com.salonia.repository.SalonRepository;
import com.salonia.repository.UsuarioRepository;
import com.salonia.security.JwtService;
import com.salonia.service.AuthService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UsuarioRepository usuarioRepository;
    private final SalonRepository salonRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Override
    public AuthResponse register(RegisterRequest request) {

        // Verificar si el correo ya existe
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un usuario con ese email"
            );
        }

        // Obtener o crear el salón
        Salon salon = salonRepository.findById(1L)
                .orElseGet(() -> {

                    Salon nuevoSalon = new Salon();

                    nuevoSalon.setNombre("Salón principal");
                    nuevoSalon.setCiudad("Ciudad por defecto");
                    nuevoSalon.setDireccion("Dirección por defecto");
                    nuevoSalon.setTelefono("0000000000");
                    nuevoSalon.setActivo(true);

                    return salonRepository.save(nuevoSalon);
                });

        // Crear usuario
        Usuario usuario = new Usuario();

        usuario.setNombre(request.nombre());
        usuario.setEmail(request.email());
        usuario.setPassword(
                passwordEncoder.encode(request.password())
        );
        usuario.setRol(request.rol());
        usuario.setSalon(salon);

        usuarioRepository.save(usuario);

        // Preparar autenticación
        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .withUsername(usuario.getEmail())
                        .password(usuario.getPassword())
                        .authorities(
                                "ROLE_" + usuario.getRol().name()
                        )
                        .build();

        // Generar token
        String token = jwtService.generateToken(userDetails);

        return new AuthResponse(
                token,
                "Bearer",
                usuario.getRol().name()
        );
    }

    @Override
    public AuthResponse login(LoginRequest request) {

        // Autenticar credenciales
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                )
        );

        // Buscar usuario
        Usuario usuario = usuarioRepository
                .findByEmail(request.email())
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Usuario no encontrado"
                        )
                );

        // Preparar datos del usuario
        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .withUsername(usuario.getEmail())
                        .password(usuario.getPassword())
                        .authorities(
                                "ROLE_" + usuario.getRol().name()
                        )
                        .build();

        // Generar token
        String token = jwtService.generateToken(userDetails);

        return new AuthResponse(
                token,
                "Bearer",
                usuario.getRol().name()
        );
    }
}