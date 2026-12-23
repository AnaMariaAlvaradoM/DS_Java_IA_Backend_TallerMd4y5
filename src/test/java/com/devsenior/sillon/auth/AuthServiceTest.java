package com.devsenior.sillon.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.auth.dto.AuthResponse;
import com.devsenior.sillon.auth.dto.LoginRequest;
import com.devsenior.sillon.auth.dto.RegistroRequest;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.CredencialesInvalidasException;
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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Clock RELOJ_FIJO = Clock.fixed(
            Instant.parse("2026-12-01T15:00:00Z"),
            ZoneId.of("America/Bogota")
    );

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
        authService = new AuthService(
                usuarioRepository,
                salonRepository,
                generadorSlug,
                passwordEncoder,
                jwtService,
                RELOJ_FIJO,
                10
        );
    }

    @Test
    void registraSalonGratisYDuenoEnUnaTransaccion() {
        RegistroRequest request = new RegistroRequest(
                "Barbería La Navaja",
                "Medellín",
                "Calle 10 # 43-20",
                "604 555 1234",
                "Camilo Ríos",
                "  CAMILO@Navaja.CO  ",
                "secreta123"
        );
        when(usuarioRepository.existsByEmail("camilo@navaja.co")).thenReturn(false);
        when(generadorSlug.generarSlugUnico("Barbería La Navaja")).thenReturn("barberia-la-navaja");
        when(passwordEncoder.encode("secreta123")).thenReturn("$2a$10$hash");
        when(salonRepository.save(any(Salon.class))).thenAnswer(inv -> {
            Salon s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(2L);
            return u;
        });
        when(jwtService.generarToken(any(UsuarioPrincipal.class))).thenReturn("jwt-token");
        when(jwtService.getExpiracionMinutos()).thenReturn(1440L);

        AuthResponse respuesta = authService.registrar(request);

        ArgumentCaptor<Salon> salonCaptor = ArgumentCaptor.forClass(Salon.class);
        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(salonRepository).save(salonCaptor.capture());
        verify(usuarioRepository).save(usuarioCaptor.capture());

        Salon salonGuardado = salonCaptor.getValue();
        assertEquals(Plan.GRATIS, salonGuardado.getPlan());
        assertEquals(10, salonGuardado.getCreditosIa());
        assertEquals("barberia-la-navaja", salonGuardado.getSlug());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0, 0), salonGuardado.getFechaCreacion());

        Usuario duenoGuardado = usuarioCaptor.getValue();
        assertEquals("camilo@navaja.co", duenoGuardado.getEmail());
        assertEquals("$2a$10$hash", duenoGuardado.getPassword());
        assertEquals(Rol.DUENO, duenoGuardado.getRol());
        assertTrue(duenoGuardado.isActivo());

        assertEquals("jwt-token", respuesta.token());
        assertEquals("Bearer", respuesta.tipo());
        assertEquals(1440L, respuesta.expiraEnMinutos());
        assertEquals(2L, respuesta.usuarioId());
        assertEquals(Rol.DUENO, respuesta.rol());
        assertEquals(1L, respuesta.salonId());
        assertEquals("barberia-la-navaja", respuesta.salonSlug());
    }

    @Test
    void rechazaRegistroConCorreoDuplicado() {
        RegistroRequest request = new RegistroRequest(
                "Salón B", "Cali", "Cra 1", "3000000000", "Ana", "ana@salon.co", "secreta123"
        );
        when(usuarioRepository.existsByEmail("ana@salon.co")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> authService.registrar(request));
        verify(salonRepository, never()).save(any());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void iniciaSesionConCredencialesValidas() {
        Salon salon = new Salon();
        salon.setId(3L);
        salon.setSlug("salon-aurora");

        Usuario usuario = new Usuario();
        usuario.setId(7L);
        usuario.setNombre("Diana Torres");
        usuario.setEmail("diana@aurora.co");
        usuario.setPassword("$2a$10$hash");
        usuario.setRol(Rol.DUENO);
        usuario.setActivo(true);
        usuario.setSalon(salon);

        when(usuarioRepository.findByEmail("diana@aurora.co")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("aurora1234", "$2a$10$hash")).thenReturn(true);
        when(jwtService.generarToken(any(UsuarioPrincipal.class))).thenReturn("token-login");
        when(jwtService.getExpiracionMinutos()).thenReturn(1440L);

        AuthResponse respuesta = authService.login(new LoginRequest(" DIANA@aurora.co ", "aurora1234"));

        assertEquals("token-login", respuesta.token());
        assertEquals(7L, respuesta.usuarioId());
        assertEquals(3L, respuesta.salonId());
        assertEquals("salon-aurora", respuesta.salonSlug());
    }

    @Test
    void rechazaLoginConContrasenaIncorrectaUsuarioInexistenteOInactivoConMensajeGenerico() {
        Salon salon = new Salon();
        salon.setId(3L);

        Usuario usuarioActivo = new Usuario();
        usuarioActivo.setId(7L);
        usuarioActivo.setEmail("diana@aurora.co");
        usuarioActivo.setPassword("$2a$10$hash");
        usuarioActivo.setRol(Rol.DUENO);
        usuarioActivo.setActivo(true);
        usuarioActivo.setSalon(salon);

        Usuario usuarioInactivo = new Usuario();
        usuarioInactivo.setId(8L);
        usuarioInactivo.setEmail("inactivo@aurora.co");
        usuarioInactivo.setPassword("$2a$10$hash");
        usuarioInactivo.setRol(Rol.ESTILISTA);
        usuarioInactivo.setActivo(false);
        usuarioInactivo.setSalon(salon);

        when(usuarioRepository.findByEmail("noexiste@aurora.co")).thenReturn(Optional.empty());
        when(usuarioRepository.findByEmail("diana@aurora.co")).thenReturn(Optional.of(usuarioActivo));
        when(passwordEncoder.matches("equivocada", "$2a$10$hash")).thenReturn(false);
        when(usuarioRepository.findByEmail("inactivo@aurora.co")).thenReturn(Optional.of(usuarioInactivo));

        CredencialesInvalidasException exNoExiste = assertThrows(
                CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest("noexiste@aurora.co", "secreta123"))
        );
        CredencialesInvalidasException exClave = assertThrows(
                CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest("diana@aurora.co", "equivocada"))
        );
        CredencialesInvalidasException exInactivo = assertThrows(
                CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest("inactivo@aurora.co", "secreta123"))
        );

        assertEquals("Credenciales inválidas", exNoExiste.getMessage());
        assertEquals(exNoExiste.getMessage(), exClave.getMessage());
        assertEquals(exNoExiste.getMessage(), exInactivo.getMessage());
    }
}
