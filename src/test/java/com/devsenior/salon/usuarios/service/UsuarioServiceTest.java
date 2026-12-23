package com.devsenior.salon.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.devsenior.salon.servicios.repository.ServicioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

class UsuarioServiceTest {
    private UsuarioRepository usuarioRepository;
    private PasswordEncoder passwordEncoder;
    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        usuarioService = new UsuarioService (usuarioRepository, mock(SalonRepository.class), passwordEncoder, mock(ServicioRepository.class));
    }

    @Test
    void usuarioDeOtroSalonSeDevuelveComoNoEncontrado() {
        when(usuarioRepository.findByIdAndSalonId(22L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> usuarioService.buscarPorId(22L,
                        new UsuarioAutenticado(10L, "staff@example.com", RolUsuario.ESTILISTA, 7L)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(usuarioRepository).findByIdAndSalonId(22L, 7L);
        verifyNoInteractions(passwordEncoder);
    }
}
