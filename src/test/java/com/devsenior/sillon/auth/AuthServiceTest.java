package com.devsenior.sillon.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsenior.sillon.compartido.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.JwtService;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private GeneradorSlug generadorSlug;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-10-20T15:30:00Z"), ZoneId.of("America/Bogota"));
        authService = new AuthService(usuarioRepository, salonRepository, generadorSlug,
                passwordEncoder, jwtService, reloj, 10);
    }

    @Test
    void registraSalonGratisYUsuarioDuenoConEmailNormalizado() {
        when(usuarioRepository.existsByEmail("ana@correo.com")).thenReturn(false);
        when(generadorSlug.generar("Barbería La Navaja")).thenReturn("barberia-la-navaja");
        when(salonRepository.save(any(Salon.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(passwordEncoder.encode("secreta123")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(jwtService.generarToken(any(Usuario.class))).thenReturn("token");
        when(jwtService.getExpiracionMinutos()).thenReturn(60L);

        RespuestaAutenticacion respuesta = authService.registrar(registro());

        ArgumentCaptor<Salon> salonCaptor = ArgumentCaptor.forClass(Salon.class);
        verify(salonRepository).save(salonCaptor.capture());
        Salon salon = salonCaptor.getValue();
        assertEquals("barberia-la-navaja", salon.getSlug());
        assertEquals(Plan.GRATIS, salon.getPlan());
        assertEquals(10, salon.getCreditosIa());
        assertEquals(LocalDateTime.of(2026, 10, 20, 10, 30, 0), salon.getFechaCreacion());
        assertEquals(LocalTime.of(8, 0), salon.getConfiguracion().getHoraApertura());
        assertEquals(LocalTime.of(19, 0), salon.getConfiguracion().getHoraCierre());

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        Usuario usuario = usuarioCaptor.getValue();
        assertEquals("ana@correo.com", usuario.getEmail());
        assertEquals("hash", usuario.getPassword());
        assertEquals(Rol.DUENO, usuario.getRol());
        assertTrue(usuario.isActivo());
        assertSame(salon, usuario.getSalon());

        assertEquals("token", respuesta.token());
        assertEquals("Bearer", respuesta.tipo());
        assertEquals(60L, respuesta.expiraEnMinutos());
        assertEquals(Rol.DUENO, respuesta.rol());
        assertEquals("Ana", respuesta.nombre());
    }

    @Test
    void rechazaCorreoDuplicadoCon409() {
        when(usuarioRepository.existsByEmail("ana@correo.com")).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> authService.registrar(registro()));

        assertEquals(409, ex.getCodigo());
    }

    @Test
    void loginConPasswordIncorrectaResponde401Generico() {
        Usuario usuario = usuario();
        when(usuarioRepository.findByEmail("ana@correo.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("mala", "hash")).thenReturn(false);

        CredencialesInvalidasException ex = assertThrows(CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest("ana@correo.com", "mala")));

        assertEquals(401, ex.getCodigo());
        assertEquals("Correo o contraseña incorrectos", ex.getMessage());
    }

    @Test
    void loginCorrectoDevuelveToken() {
        Usuario usuario = usuario();
        when(usuarioRepository.findByEmail("ana@correo.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secreta123", "hash")).thenReturn(true);
        when(jwtService.generarToken(usuario)).thenReturn("token");
        when(jwtService.getExpiracionMinutos()).thenReturn(60L);

        RespuestaAutenticacion respuesta = authService.login(new LoginRequest("ana@correo.com", "secreta123"));

        assertEquals("token", respuesta.token());
        assertEquals(Rol.DUENO, respuesta.rol());
        assertEquals("Ana", respuesta.nombre());
    }

    private RegistroRequest registro() {
        return new RegistroRequest("Barbería La Navaja", "Bogotá", "Calle 1", "3001234567",
                "Ana", " Ana@Correo.COM ", "secreta123");
    }

    private Usuario usuario() {
        Salon salon = new Salon("Barbería La Navaja", "barberia-la-navaja", "Bogotá", "Calle 1",
                "3001234567", Plan.GRATIS, 10, ConfiguracionSalon.porDefecto(),
                LocalDateTime.of(2026, 10, 20, 10, 30, 0));
        return new Usuario("Ana", "ana@correo.com", "hash", Rol.DUENO, true, salon);
    }
}
