package com.devsenior.salon.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.auth.dto.RegistroRequest;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.security.JwtService;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

class AuthServiceTest {

    private UsuarioRepository usuarioRepository;
    private SalonRepository salonRepository;
    private PasswordEncoder passwordEncoder;
    private AuthenticationManager authenticationManager;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {

        usuarioRepository =
                mock(UsuarioRepository.class);

        salonRepository =
                mock(SalonRepository.class);

        passwordEncoder =
                mock(PasswordEncoder.class);

        authenticationManager =
                mock(AuthenticationManager.class);

        jwtService =
                mock(JwtService.class);

        authService =
                new AuthService(
                        usuarioRepository,
                        salonRepository,
                        passwordEncoder,
                        authenticationManager,
                        jwtService,
                        "felipe@devsenior.com");

        when(usuarioRepository.existsByEmailIgnoreCase(anyString()))
                .thenReturn(false);

        when(salonRepository.existsBySlug(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("bcrypt-hash");

        when(salonRepository.save(any(Salon.class)))
                .thenAnswer(invocation -> {

                    Salon salon =
                            invocation.getArgument(0);

                    salon.setId(5L);

                    return salon;
                });

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(jwtService.issue(any(Usuario.class)))
                .thenReturn("signed-jwt");
    }

    @Test
    void registraSalonYDuenoConValoresPredeterminados() {

        RegistroRequest request =
                registration();

        var response =
                authService.registrar(request);

        var salonCaptor =
                forClass(Salon.class);

        var usuarioCaptor =
                forClass(Usuario.class);

        verify(salonRepository)
                .save(salonCaptor.capture());

        verify(usuarioRepository)
                .save(usuarioCaptor.capture());

        Salon salon =
                salonCaptor.getValue();

        Usuario dueno =
                usuarioCaptor.getValue();

        assertEquals(
                "peluqueria-el-nino",
                salon.getSlug());

        assertEquals(
                10,
                salon.getCreditosIa());

        assertEquals(
                LocalTime.of(8, 0),
                salon.getHoraApertura());

        assertEquals(
                LocalTime.of(19, 0),
                salon.getHoraCierre());

        assertEquals(
                30,
                salon.getIntervaloAgendaMinutos());

        assertEquals(
                RolUsuario.DUENO,
                dueno.getRol());

        assertEquals(
                "felipe.owner@example.com",
                dueno.getEmail());

        assertEquals(
                "bcrypt-hash",
                dueno.getPassword());

        assertSame(
                salon,
                dueno.getSalon());

        assertEquals(
                "peluqueria-el-nino",
                response.salonSlug());

        assertEquals(
                "signed-jwt",
                response.token());

    }

    @Test
    void agregaNumeroAlSlugCuandoYaExiste() {

        when(salonRepository.existsBySlug(
                "peluqueria-el-nino"))
                .thenReturn(true);

        when(salonRepository.existsBySlug(
                "peluqueria-el-nino-2"))
                .thenReturn(false);

        var response =
                authService.registrar(
                        registration());

        assertEquals(
                "peluqueria-el-nino-2",
                response.salonSlug());
    }

    @Test
    void normalizaElCorreoAntesDeGuardar() {

        RegistroRequest request =
                registration();

        request.setEmail(
                "  Felipe.Owner@Example.COM  ");

        authService.registrar(request);

        var usuarioCaptor =
                forClass(Usuario.class);

        verify(usuarioRepository)
                .save(usuarioCaptor.capture());

        assertEquals(
                "felipe.owner@example.com",
                usuarioCaptor.getValue().getEmail());

        verify(usuarioRepository)
                .existsByEmailIgnoreCase(
                        "felipe.owner@example.com");
    }

    @Test
    void correoReservadoParaAdminNoPuedeRegistrarseComoDueno() {

        RegistroRequest request =
                registration();

        request.setEmail(
                "  FELIPE@DEVSENIOR.COM  ");

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> authService.registrar(request));

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode());

        verify(salonRepository, never())
                .save(any(Salon.class));

        verify(usuarioRepository, never())
                .save(any(Usuario.class));
    }

    @Test
    void correoExistenteNoPermiteRegistrarOtroUsuario() {

        RegistroRequest request =
                registration();

        when(usuarioRepository.existsByEmailIgnoreCase(
                "felipe.owner@example.com"))
                .thenReturn(true);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> authService.registrar(request));

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode());

        verify(salonRepository, never())
                .save(any(Salon.class));

        verify(usuarioRepository, never())
                .save(any(Usuario.class));
    }

    private RegistroRequest registration() {

        RegistroRequest request = new RegistroRequest();

        request.setNombreSalon("Peluquería El Niño");

        request.setCiudad("Medellín");

        request.setDireccion("Calle 10 # 20-30");

        request.setNombreDueno("Felipe");

        request.setApellidoDueno("Dueno");

        request.setEmail("Felipe.Owner@Example.com");

        request.setPassword("StrongTestPass123!");

        return request;
    }
}