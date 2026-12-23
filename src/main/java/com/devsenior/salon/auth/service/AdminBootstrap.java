package com.devsenior.salon.auth.service;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    AdminBootstrap.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrap(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:felipe@devsenior.com}")
            String adminEmail,
            @Value("${ADMIN_PASSWORD:}")
            String adminPassword) {

        this.usuarioRepository =
                usuarioRepository;

        this.passwordEncoder =
                passwordEncoder;

        this.adminEmail =
                adminEmail
                        .trim()
                        .toLowerCase(Locale.ROOT);

        this.adminPassword =
                adminPassword;
    }

    @Override
    @Transactional
    public void run(
            ApplicationArguments args) {

        if (adminPassword.isBlank()) {

            logger.warn(
                    "ADMIN_PASSWORD no está configurada; "
                            + "no se creó ni modificó "
                            + "la cuenta administradora");

            return;
        }

        if (adminPassword.length() < 12) {

            throw new IllegalStateException(
                    "ADMIN_PASSWORD debe tener "
                            + "al menos 12 caracteres");
        }

        var usuarioExistente =
                usuarioRepository
                        .findByEmailIgnoreCase(
                                adminEmail);

        if (usuarioExistente.isPresent()) {

            Usuario admin =
                    usuarioExistente.get();

            if (admin.getRol()
                    != RolUsuario.ADMIN) {

                throw new IllegalStateException(
                        "ADMIN_EMAIL ya existe con "
                                + "un rol que no es ADMIN");
            }

            return;
        }

        if (usuarioRepository
                .existsByRol(
                        RolUsuario.ADMIN)) {

            throw new IllegalStateException(
                    "Ya existe otro ADMIN; configura "
                            + "ADMIN_EMAIL con la cuenta "
                            + "administradora existente");
        }

        Usuario admin = new Usuario();

        admin.setNombre("Felipe");
        admin.setApellido("ADMIN");
        admin.setEmail(adminEmail);

        admin.setPassword(
                passwordEncoder.encode(
                        adminPassword));

        admin.setRol(
                RolUsuario.ADMIN);

        admin.setActivo(true);
        admin.setSalon(null);

        usuarioRepository.save(admin);

        logger.info(
                "Cuenta administradora inicial "
                        + "creada para {}",
                adminEmail);
    }
}